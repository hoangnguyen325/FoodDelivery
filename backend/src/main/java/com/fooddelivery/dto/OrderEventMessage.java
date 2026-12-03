package com.fooddelivery.dto;

import com.fooddelivery.enums.OrderStatus;

public class OrderEventMessage {

    private String type;
    private Long orderId;
    private OrderStatus status;
    private Long restaurantId;
    private Long driverId;
    private String title;
    private String message;

    public OrderEventMessage() {
    }

    public OrderEventMessage(
            String type,
            Long orderId,
            OrderStatus status,
            Long restaurantId,
            Long driverId,
            String message) {
        this(type, orderId, status, restaurantId, driverId, null, message);
    }

    public OrderEventMessage(
            String type,
            Long orderId,
            OrderStatus status,
            Long restaurantId,
            Long driverId,
            String title,
            String message) {
        this.type = type;
        this.orderId = orderId;
        this.status = status;
        this.restaurantId = restaurantId;
        this.driverId = driverId;
        this.title = title;
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
