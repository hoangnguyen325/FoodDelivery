package com.fooddelivery.app.data.model;

public class OrderEventDto {
    private String type;
    private Long orderId;
    private String status;
    private Long restaurantId;
    private Long driverId;
    private String title;
    private String message;

    public String getType() {
        return type;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getStatus() {
        return status;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public Long getDriverId() {
        return driverId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }
}
