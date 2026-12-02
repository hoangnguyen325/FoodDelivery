package com.fooddelivery.app.utils;

public final class Constants {

    private Constants() {
    }

    // 10.0.2.2 trỏ về localhost của máy tính khi chạy trên Android Emulator.
    // Nếu chạy trên điện thoại thật cùng Wi-Fi, đổi thành IP LAN (VD: http://192.168.1.10:8080/)
    public static final String BASE_URL = "http://10.0.2.2:8080/";
    public static final String WS_BASE_URL = "ws://10.0.2.2:8080/ws";

    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_RESTAURANT = "RESTAURANT";
    public static final String ROLE_DRIVER = "DRIVER";
}
