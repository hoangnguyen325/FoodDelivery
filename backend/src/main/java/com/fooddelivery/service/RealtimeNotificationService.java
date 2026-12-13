package com.fooddelivery.service;

import com.fooddelivery.dto.NotificationResponse;
import com.fooddelivery.dto.OrderEventMessage;
import com.fooddelivery.entity.AppNotification;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.Review;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.Role;
import com.fooddelivery.repository.AppNotificationRepository;
import com.fooddelivery.repository.UserRepository;
import com.fooddelivery.websocket.WebSocketSessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

@Service
public class RealtimeNotificationService {

    private final WebSocketSessionManager sessionManager;
    private final AppNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public RealtimeNotificationService(
            WebSocketSessionManager sessionManager,
            AppNotificationRepository notificationRepository,
            UserRepository userRepository) {
        this.sessionManager = sessionManager;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public void notifyOrderCreated(Order order) {
        String restName = order.getRestaurant().getName();
        String totalStr = formatVnd(order.getTotalAmount() != null ? order.getTotalAmount().doubleValue() : 0);

        // 1. Customer: Order placed successfully
        String custTitle = "Đặt hàng thành công";
        String custMsg = "Đơn #" + order.getId() + " tại " + restName + " (" + totalStr + ") đã gửi, đang chờ quán xác nhận.";
        saveAndPushOrderEvent(
                order.getCustomer(),
                "ORDER_STATUS_CHANGED",
                order.getId(),
                order.getStatus(),
                order.getRestaurant().getId(),
                null,
                custTitle,
                custMsg
        );

        // 2. Restaurant: New order arrived
        String restTitle = "Đơn hàng mới #" + order.getId();
        String restMsg = "Khách " + order.getCustomer().getFullName() + " vừa đặt đơn #" + order.getId()
                + " (" + totalStr + "). Bấm để xác nhận!";
        saveAndPushOrderEvent(
                order.getRestaurant().getOwner(),
                "NEW_ORDER",
                order.getId(),
                order.getStatus(),
                order.getRestaurant().getId(),
                null,
                restTitle,
                restMsg
        );
    }

    public void notifyOrderStatusChanged(Order order) {
        Long orderId = order.getId();
        Long restaurantId = order.getRestaurant().getId();
        String restName = order.getRestaurant().getName();
        User driver = order.getDriver();
        Long driverId = driver != null ? driver.getId() : null;
        String driverName = driver != null ? driver.getFullName() : "tài xế";
        OrderStatus status = order.getStatus();

        switch (status) {
            case CONFIRMED -> {
                saveAndPushOrderEvent(
                        order.getCustomer(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Quán đã nhận đơn #" + orderId,
                        restName + " đã xác nhận đơn #" + orderId + " và đang chuẩn bị món cho bạn."
                );
                saveAndPushOrderEvent(
                        order.getRestaurant().getOwner(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Đã xác nhận đơn #" + orderId,
                        "Đơn #" + orderId + " đang được chuẩn bị. Nhớ báo sẵn sàng khi hoàn tất."
                );
            }
            case READY_FOR_PICKUP -> {
                if (driverId == null) {
                    saveAndPushOrderEvent(
                            order.getCustomer(),
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            null,
                            "Món ăn đã sẵn sàng",
                            restName + " đã chuẩn bị xong đơn #" + orderId + ", hệ thống đang tìm tài xế."
                    );
                    saveAndPushOrderEvent(
                            order.getRestaurant().getOwner(),
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            null,
                            "Đã báo sẵn sàng đơn #" + orderId,
                            "Đơn #" + orderId + " đã được phát thông báo tới các tài xế."
                    );

                    String driverTitle = "Đơn mới sẵn sàng nhận #" + orderId;
                    String driverMsg = restName + " có đơn #" + orderId + " cần giao tới " + order.getDeliveryAddress();
                    List<User> activeDrivers = userRepository.findByRoleAndActiveTrue(Role.DRIVER);
                    for (User drv : activeDrivers) {
                        saveNotification(drv, driverTitle, driverMsg, "ORDER_AVAILABLE", orderId, restaurantId);
                    }
                    OrderEventMessage availableEvent = new OrderEventMessage(
                            "ORDER_AVAILABLE",
                            orderId,
                            status,
                            restaurantId,
                            null,
                            driverTitle,
                            driverMsg
                    );
                    sessionManager.broadcastToRole(Role.DRIVER, availableEvent);
                } else {
                    // Driver just accepted the order
                    saveAndPushOrderEvent(
                            order.getCustomer(),
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Đã có tài xế nhận đơn #" + orderId,
                            "Tài xế " + driverName + " đã nhận đơn và đang đến " + restName + " lấy hàng."
                    );
                    saveAndPushOrderEvent(
                            order.getRestaurant().getOwner(),
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Tài xế đã nhận đơn #" + orderId,
                            "Tài xế " + driverName + " đang tới quán để lấy đơn #" + orderId + "."
                    );
                    saveAndPushOrderEvent(
                            driver,
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Nhận đơn #" + orderId + " thành công",
                            "Vui lòng di chuyển tới " + restName + " (" + order.getRestaurant().getAddress() + ") để lấy hàng."
                    );
                }
            }
            case PICKED_UP -> {
                saveAndPushOrderEvent(
                        order.getCustomer(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Tài xế đã lấy hàng #" + orderId,
                        "Tài xế " + driverName + " đã lấy đơn tại " + restName + " và chuẩn bị giao tới bạn."
                );
                saveAndPushOrderEvent(
                        order.getRestaurant().getOwner(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Tài xế đã lấy đơn #" + orderId,
                        "Tài xế " + driverName + " đã nhận món và rời quán."
                );
                if (driver != null) {
                    saveAndPushOrderEvent(
                            driver,
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Đã xác nhận lấy hàng #" + orderId,
                            "Hãy bấm 'Bắt đầu giao hàng' và di chuyển tới " + order.getDeliveryAddress()
                    );
                }
            }
            case DELIVERING -> {
                saveAndPushOrderEvent(
                        order.getCustomer(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Đơn #" + orderId + " đang được giao",
                        "Tài xế " + driverName + " đang trên đường giao tới bạn. Theo dõi vị trí trực tiếp trên bản đồ!"
                );
                saveAndPushOrderEvent(
                        order.getRestaurant().getOwner(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Đơn #" + orderId + " đang giao",
                        "Tài xế " + driverName + " đang giao đơn #" + orderId + " tới khách hàng."
                );
                if (driver != null) {
                    saveAndPushOrderEvent(
                            driver,
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Đang giao đơn #" + orderId,
                            "Đang chia sẻ vị trí trực tiếp tới khách hàng. Chúc bạn giao hàng an toàn!"
                    );
                }
            }
            case COMPLETED -> {
                saveAndPushOrderEvent(
                        order.getCustomer(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Đơn hàng #" + orderId + " đã giao thành công!",
                        "Chúc bạn ngon miệng! Hãy vào chi tiết đơn để đánh giá " + restName + " nhé."
                );
                saveAndPushOrderEvent(
                        order.getRestaurant().getOwner(),
                        "ORDER_STATUS_CHANGED",
                        orderId,
                        status,
                        restaurantId,
                        driverId,
                        "Đơn hàng #" + orderId + " đã giao hoàn tất",
                        "Tài xế " + driverName + " đã giao thành công đơn #" + orderId + " tới khách hàng."
                );
                if (driver != null) {
                    saveAndPushOrderEvent(
                            driver,
                            "ORDER_STATUS_CHANGED",
                            orderId,
                            status,
                            restaurantId,
                            driverId,
                            "Hoàn tất giao đơn #" + orderId,
                            "Bạn đã giao thành công đơn #" + orderId + " tới khách hàng!"
                    );
                }
            }
            case CANCELLED -> {
                String cancelTitle = "Đơn hàng #" + orderId + " đã bị hủy";
                String cancelMsg = "Đơn hàng #" + orderId + " tại " + restName + " đã được hủy.";
                saveAndPushOrderEvent(order.getCustomer(), "ORDER_STATUS_CHANGED", orderId, status, restaurantId, driverId, cancelTitle, cancelMsg);
                saveAndPushOrderEvent(order.getRestaurant().getOwner(), "ORDER_STATUS_CHANGED", orderId, status, restaurantId, driverId, cancelTitle, cancelMsg);
                if (driver != null) {
                    saveAndPushOrderEvent(driver, "ORDER_STATUS_CHANGED", orderId, status, restaurantId, driverId, cancelTitle, cancelMsg);
                }
            }
            default -> {
            }
        }
    }

    public void notifyReviewCreated(Review review) {
        Order order = review.getOrder();
        Restaurant restaurant = review.getRestaurant();
        String customerName = review.getCustomer().getFullName();
        String title = "Khách vừa đánh giá " + review.getRating() + "★ cho quán";
        String comment = review.getComment() != null && !review.getComment().isBlank()
                ? ": \"" + review.getComment().trim() + "\""
                : "";
        String msg = customerName + " vừa đánh giá " + review.getRating() + " sao cho đơn #" + order.getId() + comment;

        saveNotification(
                restaurant.getOwner(),
                title,
                msg,
                "NEW_REVIEW",
                order.getId(),
                restaurant.getId()
        );

        OrderEventMessage event = new OrderEventMessage(
                "NEW_REVIEW",
                order.getId(),
                order.getStatus(),
                restaurant.getId(),
                null,
                title,
                msg
        );
        sessionManager.sendToUser(restaurant.getOwner().getId(), event);
    }

    public void notifyRestaurantBannerUpdated(Restaurant restaurant) {
        String title = "Đã cập nhật thông tin cửa hàng";
        String msg = "Banner và giới thiệu của " + restaurant.getName() + " đã hiển thị cho khách hàng.";
        saveNotification(
                restaurant.getOwner(),
                title,
                msg,
                "BANNER_UPDATED",
                null,
                restaurant.getId()
        );
    }

    public void notifySecurityEvent(User user, String title, String message) {
        saveNotification(user, title, message, "SECURITY", null, null);
    }

    public List<NotificationResponse> getUserNotifications(Long userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        AppNotification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông báo"));
        if (!n.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không có quyền truy cập thông báo này");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n = notificationRepository.save(n);
        }
        return NotificationResponse.from(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsReadByUserId(userId);
    }

    private void saveAndPushOrderEvent(
            User recipient,
            String eventType,
            Long orderId,
            OrderStatus status,
            Long restaurantId,
            Long driverId,
            String title,
            String message) {
        if (recipient == null) {
            return;
        }
        saveNotification(recipient, title, message, eventType, orderId, restaurantId);
        OrderEventMessage event = new OrderEventMessage(
                eventType,
                orderId,
                status,
                restaurantId,
                driverId,
                title,
                message
        );
        sessionManager.sendToUser(recipient.getId(), event);
    }

    private void saveNotification(
            User recipient,
            String title,
            String message,
            String type,
            Long orderId,
            Long restaurantId) {
        if (recipient == null) {
            return;
        }
        AppNotification notification = new AppNotification();
        notification.setUser(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setOrderId(orderId);
        notification.setRestaurantId(restaurantId);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    private String formatVnd(double amount) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(Math.round(amount)) + "đ";
    }
}
