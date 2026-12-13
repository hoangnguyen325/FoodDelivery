package com.fooddelivery.app.data.api;

import com.fooddelivery.app.data.model.*;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.*;

public interface ApiService {

    // Auth & User
    @POST("api/v1/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/v1/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @POST("api/v1/auth/forgot-password")
    Call<ForgotPasswordResponse> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("api/v1/auth/reset-password")
    Call<SimpleMessageResponse> resetPassword(@Body ResetPasswordRequest request);

    @GET("api/v1/users/me")
    Call<UserProfileDto> getMyProfile();

    @PUT("api/v1/users/me")
    Call<UserProfileDto> updateMyProfile(@Body UpdateProfileRequest request);

    @POST("api/v1/users/me/change-password")
    Call<SimpleMessageResponse> changePassword(@Body ChangePasswordRequest request);

    // Public Restaurants
    @GET("api/v1/restaurants")
    Call<List<RestaurantDto>> searchRestaurants(@Query("keyword") String keyword);

    @GET("api/v1/restaurants/{id}")
    Call<RestaurantDto> getRestaurant(@Path("id") long id);

    @GET("api/v1/restaurants/{id}/menu")
    Call<List<MenuItemDto>> getPublicMenu(@Path("id") long id);

    @GET("api/v1/restaurants/{id}/reviews")
    Call<List<ReviewDto>> getRestaurantReviews(@Path("id") long id);

    // Customer Orders
    @POST("api/v1/orders")
    Call<OrderDto> createOrder(@Body CreateOrderRequest request);

    @GET("api/v1/orders/my")
    Call<List<OrderDto>> getMyOrders();

    @GET("api/v1/orders/{id}")
    Call<OrderDto> getCustomerOrderDetail(@Path("id") long id);

    @GET("api/v1/orders/{id}/location")
    Call<LocationDto> getDriverLocation(@Path("id") long id);

    @POST("api/v1/orders/{id}/reviews")
    Call<ReviewDto> createReview(@Path("id") long id, @Body ReviewRequest request);

    // Restaurant Owner
    @GET("api/v1/restaurant/profile")
    Call<RestaurantDto> getMyRestaurantProfile();

    @PUT("api/v1/restaurant/profile")
    Call<RestaurantDto> updateMyRestaurantProfile(@Body UpdateRestaurantRequest request);

    @Multipart
    @POST("api/v1/restaurant/banner-image")
    Call<RestaurantDto> uploadRestaurantBannerImage(@Part MultipartBody.Part file);

    @GET("api/v1/restaurant/menu")
    Call<List<MenuItemDto>> getMyRestaurantMenu();

    @POST("api/v1/restaurant/menu")
    Call<MenuItemDto> addMenuItem(@Body MenuItemRequest request);

    @PUT("api/v1/restaurant/menu/{itemId}")
    Call<MenuItemDto> updateMenuItem(@Path("itemId") long itemId, @Body MenuItemRequest request);

    @DELETE("api/v1/restaurant/menu/{itemId}")
    Call<Void> deleteMenuItem(@Path("itemId") long itemId);

    @GET("api/v1/restaurant/orders")
    Call<List<OrderDto>> getRestaurantOrders(@Query("status") String status);

    @GET("api/v1/restaurant/orders/{id}")
    Call<OrderDto> getRestaurantOrderDetail(@Path("id") long id);

    @PATCH("api/v1/restaurant/orders/{id}/status")
    Call<OrderDto> updateRestaurantOrderStatus(@Path("id") long id, @Body UpdateOrderStatusRequest request);

    // Driver
    @GET("api/v1/driver/orders/available")
    Call<List<OrderDto>> getAvailableDriverOrders();

    @GET("api/v1/driver/orders/{id}")
    Call<OrderDto> getDriverOrderDetail(@Path("id") long id);

    @POST("api/v1/driver/orders/{id}/accept")
    Call<OrderDto> acceptDriverOrder(@Path("id") long id);

    @PATCH("api/v1/driver/orders/{id}/status")
    Call<OrderDto> updateDriverOrderStatus(@Path("id") long id, @Body UpdateOrderStatusRequest request);

    @GET("api/v1/driver/orders/history")
    Call<List<OrderDto>> getDriverHistory();

    // Notifications (All roles)
    @GET("api/v1/notifications")
    Call<List<NotificationDto>> getMyNotifications();

    @GET("api/v1/notifications/unread-count")
    Call<UnreadCountDto> getUnreadNotificationCount();

    @PATCH("api/v1/notifications/{id}/read")
    Call<NotificationDto> markNotificationAsRead(@Path("id") long id);

    @PATCH("api/v1/notifications/read-all")
    Call<Void> markAllNotificationsAsRead();
}
