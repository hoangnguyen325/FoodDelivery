package com.fooddelivery.controller;

import com.fooddelivery.dto.*;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.security.CustomUserDetails;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.RestaurantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/restaurant")
public class RestaurantOwnerController {

    private final RestaurantService restaurantService;
    private final OrderService orderService;

    public RestaurantOwnerController(RestaurantService restaurantService, OrderService orderService) {
        this.restaurantService = restaurantService;
        this.orderService = orderService;
    }

    @GetMapping("/profile")
    public ResponseEntity<RestaurantResponse> getMyRestaurant(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(restaurantService.getMyRestaurant(userDetails.getId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<RestaurantResponse> updateMyRestaurant(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateRestaurantRequest request) {
        return ResponseEntity.ok(restaurantService.updateMyRestaurant(userDetails.getId(), request));
    }

    @PostMapping(value = "/banner-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RestaurantResponse> uploadBannerImage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(restaurantService.uploadBannerImage(userDetails.getId(), file));
    }

    @GetMapping("/menu")
    public ResponseEntity<List<MenuItemResponse>> getMyMenu(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(restaurantService.getMyMenu(userDetails.getId()));
    }

    @PostMapping("/menu")
    public ResponseEntity<MenuItemResponse> addMenuItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(restaurantService.addMenuItem(userDetails.getId(), request));
    }

    @PutMapping("/menu/{itemId}")
    public ResponseEntity<MenuItemResponse> updateMenuItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long itemId,
            @Valid @RequestBody MenuItemRequest request) {
        return ResponseEntity.ok(restaurantService.updateMenuItem(userDetails.getId(), itemId, request));
    }

    @DeleteMapping("/menu/{itemId}")
    public ResponseEntity<Void> deleteMenuItem(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long itemId) {
        restaurantService.deleteMenuItem(userDetails.getId(), itemId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getOrders(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) OrderStatus status) {
        return ResponseEntity.ok(orderService.getRestaurantOrders(userDetails.getId(), status));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderResponse> getOrderDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderDetailForUser(id, userDetails.getUser()));
    }

    @PatchMapping("/orders/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(
                orderService.updateOrderStatusByRestaurant(userDetails.getId(), id, request.getStatus())
        );
    }
}
