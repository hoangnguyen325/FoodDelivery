package com.fooddelivery.app.data.model;

import java.util.List;

public class CreateOrderRequest {
    private long restaurantId;
    private List<OrderItemInput> items;
    private String deliveryAddress;
    private double deliveryLat;
    private double deliveryLng;
    private String paymentMethod;

    public static class OrderItemInput {
        private long menuItemId;
        private int quantity;

        public OrderItemInput(long menuItemId, int quantity) {
            this.menuItemId = menuItemId;
            this.quantity = quantity;
        }
    }

    public CreateOrderRequest(
            long restaurantId,
            List<OrderItemInput> items,
            String deliveryAddress,
            double deliveryLat,
            double deliveryLng,
            String paymentMethod) {
        this.restaurantId = restaurantId;
        this.items = items;
        this.deliveryAddress = deliveryAddress;
        this.deliveryLat = deliveryLat;
        this.deliveryLng = deliveryLng;
        this.paymentMethod = paymentMethod;
    }
}
