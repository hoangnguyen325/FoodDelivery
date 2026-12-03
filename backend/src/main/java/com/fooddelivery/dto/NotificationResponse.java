package com.fooddelivery.dto;

import com.fooddelivery.entity.AppNotification;

import java.time.Instant;

public class NotificationResponse {

    private Long id;
    private String title;
    private String message;
    private String type;
    private Long orderId;
    private Long restaurantId;
    private boolean read;
    private Instant createdAt;

    public static NotificationResponse from(AppNotification notification) {
        NotificationResponse dto = new NotificationResponse();
        dto.id = notification.getId();
        dto.title = notification.getTitle();
        dto.message = notification.getMessage();
        dto.type = notification.getType();
        dto.orderId = notification.getOrderId();
        dto.restaurantId = notification.getRestaurantId();
        dto.read = notification.isRead();
        dto.createdAt = notification.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getType() {
        return type;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public boolean isRead() {
        return read;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
