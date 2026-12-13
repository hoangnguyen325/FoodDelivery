package com.fooddelivery.app.data.model;

public class ForgotPasswordResponse {
    private String message;
    private String email;
    private String maskedPhone;
    private long expiresInSeconds;
    private String demoOtp;

    public String getMessage() {
        return message;
    }

    public String getEmail() {
        return email;
    }

    public String getMaskedPhone() {
        return maskedPhone;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public String getDemoOtp() {
        return demoOtp;
    }
}
