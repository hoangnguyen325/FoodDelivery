package com.fooddelivery.dto;

public class ForgotPasswordResponse {

    private String message;
    private String email;
    private String maskedPhone;
    private long expiresInSeconds;
    private String demoOtp;

    public ForgotPasswordResponse(
            String message,
            String email,
            String maskedPhone,
            long expiresInSeconds,
            String demoOtp) {
        this.message = message;
        this.email = email;
        this.maskedPhone = maskedPhone;
        this.expiresInSeconds = expiresInSeconds;
        this.demoOtp = demoOtp;
    }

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
