package com.fooddelivery.app.data.model;

public class UserProfileDto {
    private long id;
    private String email;
    private String fullName;
    private String phone;
    private String address;
    private Double latitude;
    private Double longitude;
    private String role;

    public long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getRole() {
        return role;
    }
}
