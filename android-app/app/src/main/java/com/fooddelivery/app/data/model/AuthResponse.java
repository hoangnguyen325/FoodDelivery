package com.fooddelivery.app.data.model;

public class AuthResponse {
    private String accessToken;
    private long userId;
    private String email;
    private String fullName;
    private String role;

    public String getAccessToken() {
        return accessToken;
    }

    public long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }
}
