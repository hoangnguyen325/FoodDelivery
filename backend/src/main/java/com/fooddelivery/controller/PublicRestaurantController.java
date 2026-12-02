package com.fooddelivery.controller;

import com.fooddelivery.dto.MenuItemResponse;
import com.fooddelivery.dto.RestaurantResponse;
import com.fooddelivery.dto.ReviewResponse;
import com.fooddelivery.service.RestaurantService;
import com.fooddelivery.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/restaurants")
public class PublicRestaurantController {

    private final RestaurantService restaurantService;
    private final ReviewService reviewService;

    public PublicRestaurantController(RestaurantService restaurantService, ReviewService reviewService) {
        this.restaurantService = restaurantService;
        this.reviewService = reviewService;
    }

    @GetMapping
    public ResponseEntity<List<RestaurantResponse>> searchRestaurants(
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(restaurantService.searchRestaurants(keyword));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RestaurantResponse> getRestaurant(@PathVariable Long id) {
        return ResponseEntity.ok(restaurantService.getRestaurant(id));
    }

    @GetMapping("/{id}/menu")
    public ResponseEntity<List<MenuItemResponse>> getPublicMenu(@PathVariable Long id) {
        return ResponseEntity.ok(restaurantService.getPublicMenu(id));
    }

    @GetMapping("/{id}/reviews")
    public ResponseEntity<List<ReviewResponse>> getRestaurantReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getRestaurantReviews(id));
    }
}
