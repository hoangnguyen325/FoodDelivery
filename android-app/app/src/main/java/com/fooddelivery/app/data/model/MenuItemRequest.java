package com.fooddelivery.app.data.model;

public class MenuItemRequest {
    private String name;
    private String description;
    private double price;
    private boolean available;

    public MenuItemRequest(String name, String description, double price, boolean available) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.available = available;
    }
}
