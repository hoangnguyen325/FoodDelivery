package com.fooddelivery.app.data.model;

public class NotificationDto {
    private long id;
    private String title;
    private String message;
    private String type;
    private Long orderId;
    private Long restaurantId;
    private boolean read;
    private String createdAt;

    public long getId() {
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

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
