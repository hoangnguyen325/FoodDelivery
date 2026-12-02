package com.fooddelivery.controller;

import com.fooddelivery.dto.OrderResponse;
import com.fooddelivery.dto.UpdateOrderStatusRequest;
import com.fooddelivery.security.CustomUserDetails;
import com.fooddelivery.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/driver/orders")
public class DriverOrderController {

    private final OrderService orderService;

    public DriverOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/available")
    public ResponseEntity<List<OrderResponse>> getAvailableOrders() {
        return ResponseEntity.ok(orderService.getAvailableOrdersForDriver());
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<OrderResponse> acceptOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.acceptOrderByDriver(userDetails.getUser(), id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrderDetailForUser(id, userDetails.getUser()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(
                orderService.updateOrderStatusByDriver(userDetails.getId(), id, request.getStatus())
        );
    }

    @GetMapping("/history")
    public ResponseEntity<List<OrderResponse>> getDriverHistory(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(orderService.getDriverHistory(userDetails.getId()));
    }
}
