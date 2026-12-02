package com.fooddelivery.service;

import com.fooddelivery.dto.CreateOrderRequest;
import com.fooddelivery.dto.OrderResponse;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.OrderItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.PaymentMethod;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final RestaurantService restaurantService;
    private final MenuItemRepository menuItemRepository;
    private final RealtimeNotificationService notificationService;
    private final TrackingService trackingService;

    public OrderService(
            OrderRepository orderRepository,
            RestaurantService restaurantService,
            MenuItemRepository menuItemRepository,
            RealtimeNotificationService notificationService,
            TrackingService trackingService) {
        this.orderRepository = orderRepository;
        this.restaurantService = restaurantService;
        this.menuItemRepository = menuItemRepository;
        this.notificationService = notificationService;
        this.trackingService = trackingService;
    }

    @Transactional
    public OrderResponse createOrder(User customer, CreateOrderRequest request) {
        Restaurant restaurant = restaurantService.findRestaurantById(request.getRestaurantId());
        if (!restaurant.isOpen()) {
            throw new IllegalStateException("Nhà hàng hiện đang đóng cửa");
        }

        Order order = new Order();
        order.setCustomer(customer);
        order.setRestaurant(restaurant);
        order.setStatus(OrderStatus.PENDING);
        order.setDeliveryAddress(request.getDeliveryAddress().trim());
        order.setDeliveryLat(request.getDeliveryLat());
        order.setDeliveryLng(request.getDeliveryLng());
        order.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : PaymentMethod.CASH);

        BigDecimal foodTotal = BigDecimal.ZERO;
        for (CreateOrderRequest.OrderItemInput input : request.getItems()) {
            MenuItem menuItem = menuItemRepository.findById(input.getMenuItemId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy món ăn id=" + input.getMenuItemId()));

            if (!menuItem.getRestaurant().getId().equals(restaurant.getId())) {
                throw new IllegalArgumentException("Món ăn không thuộc nhà hàng đã chọn");
            }
            if (!menuItem.isAvailable()) {
                throw new IllegalStateException("Món '" + menuItem.getName() + "' hiện đã hết");
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setMenuItem(menuItem);
            orderItem.setQuantity(input.getQuantity());
            orderItem.setUnitPrice(menuItem.getPrice());
            order.addItem(orderItem);

            foodTotal = foodTotal.add(menuItem.getPrice().multiply(BigDecimal.valueOf(input.getQuantity())));
        }

        BigDecimal deliveryFee = calculateDeliveryFee(
                restaurant.getLatitude(),
                restaurant.getLongitude(),
                request.getDeliveryLat(),
                request.getDeliveryLng()
        );

        order.setFoodTotal(foodTotal);
        order.setDeliveryFee(deliveryFee);
        order.setTotalAmount(foodTotal.add(deliveryFee));

        Order savedOrder = orderRepository.save(order);
        notificationService.notifyOrderCreated(savedOrder);
        return OrderResponse.from(savedOrder);
    }

    public List<OrderResponse> getCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    public OrderResponse getOrderDetailForUser(Long orderId, User user) {
        Order order = findOrderById(orderId);
        boolean isCustomer = order.getCustomer().getId().equals(user.getId());
        boolean isRestaurantOwner = order.getRestaurant().getOwner().getId().equals(user.getId());
        boolean isDriver = order.getDriver() != null && order.getDriver().getId().equals(user.getId());

        if (!isCustomer && !isRestaurantOwner && !isDriver) {
            throw new IllegalArgumentException("Bạn không có quyền xem đơn hàng này");
        }
        return OrderResponse.from(order);
    }

    public List<OrderResponse> getRestaurantOrders(Long ownerId, OrderStatus status) {
        Restaurant restaurant = restaurantService.findRestaurantByOwnerId(ownerId);
        List<Order> orders = (status == null)
                ? orderRepository.findByRestaurantIdOrderByCreatedAtDesc(restaurant.getId())
                : orderRepository.findByRestaurantIdAndStatusOrderByCreatedAtDesc(restaurant.getId(), status);
        return orders.stream().map(OrderResponse::from).toList();
    }

    @Transactional
    public OrderResponse updateOrderStatusByRestaurant(Long ownerId, Long orderId, OrderStatus newStatus) {
        Restaurant restaurant = restaurantService.findRestaurantByOwnerId(ownerId);
        Order order = findOrderById(orderId);

        if (!order.getRestaurant().getId().equals(restaurant.getId())) {
            throw new IllegalArgumentException("Đơn hàng không thuộc nhà hàng của bạn");
        }

        OrderStatus current = order.getStatus();
        boolean valid = (current == OrderStatus.PENDING && (newStatus == OrderStatus.CONFIRMED || newStatus == OrderStatus.CANCELLED))
                || (current == OrderStatus.CONFIRMED && (newStatus == OrderStatus.READY_FOR_PICKUP || newStatus == OrderStatus.CANCELLED));

        if (!valid) {
            throw new IllegalStateException("Không thể chuyển trạng thái từ " + current + " sang " + newStatus);
        }

        order.setStatus(newStatus);
        Order savedOrder = orderRepository.save(order);
        if (newStatus == OrderStatus.CANCELLED) {
            trackingService.clearOrderLocation(savedOrder.getId());
        }
        notificationService.notifyOrderStatusChanged(savedOrder);
        return OrderResponse.from(savedOrder);
    }

    public List<OrderResponse> getAvailableOrdersForDriver() {
        return orderRepository.findByStatusAndDriverIsNullOrderByCreatedAtAsc(OrderStatus.READY_FOR_PICKUP)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional
    public OrderResponse acceptOrderByDriver(User driver, Long orderId) {
        Order order = findOrderById(orderId);
        if (order.getStatus() != OrderStatus.READY_FOR_PICKUP) {
            throw new IllegalStateException("Đơn hàng chưa sẵn sàng để nhận giao");
        }
        if (order.getDriver() != null) {
            throw new IllegalStateException("Đơn hàng đã có tài xế khác nhận");
        }
        order.setDriver(driver);
        Order savedOrder = orderRepository.save(order);
        notificationService.notifyOrderStatusChanged(savedOrder);
        return OrderResponse.from(savedOrder);
    }

    @Transactional
    public OrderResponse updateOrderStatusByDriver(Long driverId, Long orderId, OrderStatus newStatus) {
        Order order = findOrderById(orderId);
        if (order.getDriver() == null || !order.getDriver().getId().equals(driverId)) {
            throw new IllegalArgumentException("Bạn không phải tài xế của đơn hàng này");
        }

        OrderStatus current = order.getStatus();
        boolean valid = (current == OrderStatus.READY_FOR_PICKUP && newStatus == OrderStatus.PICKED_UP)
                || (current == OrderStatus.PICKED_UP && newStatus == OrderStatus.DELIVERING)
                || (current == OrderStatus.DELIVERING && newStatus == OrderStatus.COMPLETED);

        if (!valid) {
            throw new IllegalStateException("Không thể chuyển trạng thái từ " + current + " sang " + newStatus);
        }

        order.setStatus(newStatus);
        Order savedOrder = orderRepository.save(order);
        if (newStatus == OrderStatus.COMPLETED) {
            trackingService.clearOrderLocation(savedOrder.getId());
        }
        notificationService.notifyOrderStatusChanged(savedOrder);
        return OrderResponse.from(savedOrder);
    }

    public List<OrderResponse> getDriverHistory(Long driverId) {
        return orderRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
                .stream()
                .map(OrderResponse::from)
                .toList();
    }

    public Order findOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng id=" + orderId));
    }

    private BigDecimal calculateDeliveryFee(double lat1, double lng1, double lat2, double lng2) {
        double distanceKm = haversineKm(lat1, lng1, lat2, lng2);
        double baseFee = 15000.0;
        double extraKm = Math.max(0.0, distanceKm - 2.0);
        double rawFee = baseFee + extraKm * 5000.0;
        long rounded = Math.round(rawFee / 1000.0) * 1000L;
        return BigDecimal.valueOf(rounded);
    }

    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        final double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }
}
