package com.fooddelivery.app.data.model;

public class MenuItemDto {
    private long id;
    private long restaurantId;
    private String name;
    private String description;
    private double price;
    private boolean available;
    private String imageUrl;

    public long getId() {
        return id;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public double getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getImageUrl() {
        return imageUrl;
    }
}
