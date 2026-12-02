package com.fooddelivery.app.data.model;

public class ReviewDto {
    private long id;
    private long orderId;
    private long customerId;
    private String customerName;
    private int rating;
    private String comment;
    private String createdAt;

    public long getId() {
        return id;
    }

    public long getOrderId() {
        return orderId;
    }

    public long getCustomerId() {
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

    public String getCreatedAt() {
        return createdAt;
    }
}
