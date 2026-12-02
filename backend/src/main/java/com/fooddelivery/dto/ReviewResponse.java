package com.fooddelivery.dto;

import com.fooddelivery.entity.Review;

import java.time.Instant;

public class ReviewResponse {

    private Long id;
    private Long orderId;
    private Long customerId;
    private String customerName;
    private int rating;
    private String comment;
    private Instant createdAt;

    public static ReviewResponse from(Review review) {
        ReviewResponse dto = new ReviewResponse();
        dto.id = review.getId();
        dto.orderId = review.getOrder().getId();
        dto.customerId = review.getCustomer().getId();
        dto.customerName = review.getCustomer().getFullName();
        dto.rating = review.getRating();
        dto.comment = review.getComment();
        dto.createdAt = review.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
