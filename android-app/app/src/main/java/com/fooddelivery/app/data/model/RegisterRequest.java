package com.fooddelivery.app.data.model;

public class RegisterRequest {
    private String email;
    private String password;
    private String fullName;
    private String phone;
    private String role;
    private String restaurantName;
    private String restaurantAddress;
    private Double restaurantLat;
    private Double restaurantLng;

    public RegisterRequest(String email, String password, String fullName, String phone, String role) {
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
    }

    public void setRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
    }

    public void setRestaurantAddress(String restaurantAddress) {
        this.restaurantAddress = restaurantAddress;
    }

    public void setRestaurantLat(Double restaurantLat) {
        this.restaurantLat = restaurantLat;
    }

    public void setRestaurantLng(Double restaurantLng) {
        this.restaurantLng = restaurantLng;
    }
}
