package com.fooddelivery.app.data.model;

public class ResetPasswordRequest {
    private final String phone;
    private final String email;
    private final String otp;
    private final String newPassword;

    public ResetPasswordRequest(String phone, String email, String otp, String newPassword) {
        this.phone = phone;
        this.email = email;
        this.otp = otp;
        this.newPassword = newPassword;
    }
}
