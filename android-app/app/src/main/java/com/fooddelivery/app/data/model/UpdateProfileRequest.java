package com.fooddelivery.app.data.model;

public class UpdateProfileRequest {
    private String fullName;
    private String phone;
    private String address;
    private Double latitude;
    private Double longitude;

    public UpdateProfileRequest(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }

    public UpdateProfileRequest(String fullName, String phone, String address, Double latitude, Double longitude) {
        this.fullName = fullName;
        this.phone = phone;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
