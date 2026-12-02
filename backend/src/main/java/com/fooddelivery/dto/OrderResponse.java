package com.fooddelivery.dto;

import com.fooddelivery.entity.Order;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class OrderResponse {

    private Long id;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private Long restaurantId;
    private String restaurantName;
    private String restaurantAddress;
    private double restaurantLat;
    private double restaurantLng;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private OrderStatus status;
    private BigDecimal foodTotal;
    private BigDecimal deliveryFee;
    private BigDecimal totalAmount;
    private String deliveryAddress;
    private double deliveryLat;
    private double deliveryLng;
    private PaymentMethod paymentMethod;
    private List<OrderItemResponse> items;
    private Instant createdAt;

    public static OrderResponse from(Order order) {
        OrderResponse dto = new OrderResponse();
        dto.id = order.getId();
        dto.customerId = order.getCustomer().getId();
        dto.customerName = order.getCustomer().getFullName();
        dto.customerPhone = order.getCustomer().getPhone();
        dto.restaurantId = order.getRestaurant().getId();
        dto.restaurantName = order.getRestaurant().getName();
        dto.restaurantAddress = order.getRestaurant().getAddress();
        dto.restaurantLat = order.getRestaurant().getLatitude();
        dto.restaurantLng = order.getRestaurant().getLongitude();
        if (order.getDriver() != null) {
            dto.driverId = order.getDriver().getId();
            dto.driverName = order.getDriver().getFullName();
            dto.driverPhone = order.getDriver().getPhone();
        }
        dto.status = order.getStatus();
        dto.foodTotal = order.getFoodTotal();
        dto.deliveryFee = order.getDeliveryFee();
        dto.totalAmount = order.getTotalAmount();
        dto.deliveryAddress = order.getDeliveryAddress();
        dto.deliveryLat = order.getDeliveryLat();
        dto.deliveryLng = order.getDeliveryLng();
        dto.paymentMethod = order.getPaymentMethod();
        dto.items = order.getItems().stream().map(OrderItemResponse::from).toList();
        dto.createdAt = order.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public String getRestaurantAddress() {
        return restaurantAddress;
    }

    public double getRestaurantLat() {
        return restaurantLat;
    }

    public double getRestaurantLng() {
        return restaurantLng;
    }

    public Long getDriverId() {
        return driverId;
    }

    public String getDriverName() {
        return driverName;
    }

    public String getDriverPhone() {
        return driverPhone;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getFoodTotal() {
        return foodTotal;
    }

    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public double getDeliveryLat() {
        return deliveryLat;
    }

    public double getDeliveryLng() {
        return deliveryLng;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public List<OrderItemResponse> getItems() {
        return items;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
