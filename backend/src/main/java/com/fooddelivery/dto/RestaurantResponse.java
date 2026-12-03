package com.fooddelivery.dto;

import com.fooddelivery.entity.Restaurant;

public class RestaurantResponse {

    private Long id;
    private String name;
    private String address;
    private double latitude;
    private double longitude;
    private boolean open;
    private String imageUrl;
    private String bannerImageUrl;
    private String bannerText;

    public static RestaurantResponse from(Restaurant restaurant) {
        RestaurantResponse dto = new RestaurantResponse();
        dto.id = restaurant.getId();
        dto.name = restaurant.getName();
        dto.address = restaurant.getAddress();
        dto.latitude = restaurant.getLatitude();
        dto.longitude = restaurant.getLongitude();
        dto.open = restaurant.isOpen();
        dto.imageUrl = restaurant.getImageUrl();
        dto.bannerImageUrl = restaurant.getBannerImageUrl();
        dto.bannerText = restaurant.getBannerText();
        return dto;
    }

    public Long getId() {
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
