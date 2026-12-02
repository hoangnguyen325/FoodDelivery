package com.fooddelivery.dto;

import com.fooddelivery.entity.User;
import com.fooddelivery.enums.Role;

public class UserProfileResponse {

    private Long id;
    private String email;
    private String fullName;
    private String phone;
    private String address;
    private Double latitude;
    private Double longitude;
    private Role role;

    public static UserProfileResponse from(User user) {
        UserProfileResponse response = new UserProfileResponse();
        response.id = user.getId();
        response.email = user.getEmail();
        response.fullName = user.getFullName();
        response.phone = user.getPhone();
        response.address = user.getAddress();
        response.latitude = user.getLatitude();
        response.longitude = user.getLongitude();
        response.role = user.getRole();
        return response;
    }

    public Long getId() {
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

    public Role getRole() {
        return role;
    }
}
