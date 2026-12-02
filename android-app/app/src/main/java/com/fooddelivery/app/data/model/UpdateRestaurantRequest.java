package com.fooddelivery.app.data.model;

public class UpdateRestaurantRequest {
    private String name;
    private String address;
    private double latitude;
    private double longitude;
    private boolean open;

    public UpdateRestaurantRequest(String name, String address, double latitude, double longitude, boolean open) {
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.open = open;
    }
}
