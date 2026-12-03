package com.fooddelivery.app.data.model;

public class UpdateRestaurantRequest {
    private String name;
    private String address;
    private double latitude;
    private double longitude;
    private boolean open;
    private String bannerImageUrl;
    private String bannerText;

    public UpdateRestaurantRequest(String name, String address, double latitude, double longitude, boolean open) {
        this(name, address, latitude, longitude, open, null, null);
    }

    public UpdateRestaurantRequest(
            String name,
            String address,
            double latitude,
            double longitude,
            boolean open,
            String bannerImageUrl,
            String bannerText) {
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.open = open;
        this.bannerImageUrl = bannerImageUrl;
        this.bannerText = bannerText;
    }
}
