package com.fooddelivery.dto;

import com.fooddelivery.entity.MenuItem;

import java.math.BigDecimal;

public class MenuItemResponse {

    private Long id;
    private Long restaurantId;
    private String name;
    private String description;
    private BigDecimal price;
    private boolean available;
    private String imageUrl;

    public static MenuItemResponse from(MenuItem item) {
        MenuItemResponse dto = new MenuItemResponse();
        dto.id = item.getId();
        dto.restaurantId = item.getRestaurant().getId();
        dto.name = item.getName();
        dto.description = item.getDescription();
        dto.price = item.getPrice();
        dto.available = item.isAvailable();
        dto.imageUrl = item.getImageUrl();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public String getImageUrl() {
        return imageUrl;
    }
}
