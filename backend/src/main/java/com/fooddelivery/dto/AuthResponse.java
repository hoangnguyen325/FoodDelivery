package com.fooddelivery.dto;

import com.fooddelivery.enums.Role;

public class AuthResponse {

    private String accessToken;
    private Long userId;
    private String email;
    private String fullName;
    private Role role;

    public AuthResponse(String accessToken, Long userId, String email, String fullName, Role role) {
        this.accessToken = accessToken;
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }
}
