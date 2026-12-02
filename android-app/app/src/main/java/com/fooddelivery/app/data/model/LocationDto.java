package com.fooddelivery.app.data.model;

public class LocationDto {
    private String type;
    private Long orderId;
    private Long driverId;
    private Double lat;
    private Double lng;
    private String timestamp;

    public String getType() {
        return type;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getDriverId() {
        return driverId;
    }

    public Double getLat() {
        return lat;
    }

    public Double getLng() {
        return lng;
    }

    public String getTimestamp() {
        return timestamp;
    }
}
