package com.fooddelivery.app.data.model;

public class ForgotPasswordRequest {
    private final String phone;
    private final String email;

    public ForgotPasswordRequest(String phone, String email) {
        this.phone = phone;
        this.email = email;
    }
}
