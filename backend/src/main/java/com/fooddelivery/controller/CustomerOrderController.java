package com.fooddelivery.controller;

import com.fooddelivery.dto.CreateOrderRequest;
import com.fooddelivery.dto.LocationMessage;
import com.fooddelivery.dto.OrderResponse;
import com.fooddelivery.dto.ReviewRequest;
import com.fooddelivery.dto.ReviewResponse;
import com.fooddelivery.security.CustomUserDetails;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.ReviewService;
import com.fooddelivery.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class CustomerOrderController {

    private final OrderService orderService;
    private final ReviewService reviewService;
    private final TrackingService trackingService;

    public CustomerOrderController(
            OrderService orderService,
            ReviewService reviewService,
            TrackingService trackingService) {
        this.orderService = orderService;
        this.reviewService = reviewService;
        this.trackingService = trackingService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.createOrder(userDetails.getUser(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(orderService.getCustomerOrders(userDetails.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderDetailForUser(id, userDetails.getUser()));
    }

    @GetMapping("/{id}/location")
    public ResponseEntity<LocationMessage> getDriverLocation(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        orderService.getOrderDetailForUser(id, userDetails.getUser());
        return trackingService.getLatestLocation(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/reviews")
    public ResponseEntity<ReviewResponse> createReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.createReview(userDetails.getUser(), id, request));
    }
}
