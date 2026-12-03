package com.fooddelivery.app.data.model;

public class RestaurantDto {
    private long id;
    private String name;
    private String address;
    private double latitude;
    private double longitude;
    private boolean open;
    private String imageUrl;
    private String bannerImageUrl;
    private String bannerText;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public boolean isOpen() {
        return open;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getBannerImageUrl() {
        return bannerImageUrl;
    }

    public String getBannerText() {
        return bannerText;
    }
}
