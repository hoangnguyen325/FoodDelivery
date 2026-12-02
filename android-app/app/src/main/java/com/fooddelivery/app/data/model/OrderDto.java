package com.fooddelivery.app.data.model;

import java.util.List;

public class OrderDto {
    private long id;
    private long customerId;
    private String customerName;
    private String customerPhone;
    private long restaurantId;
    private String restaurantName;
    private String restaurantAddress;
    private double restaurantLat;
    private double restaurantLng;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String status;
    private double foodTotal;
    private double deliveryFee;
    private double totalAmount;
    private String deliveryAddress;
    private double deliveryLat;
    private double deliveryLng;
    private String paymentMethod;
    private List<OrderItemDto> items;
    private String createdAt;

    public static class OrderItemDto {
        private long id;
        private long menuItemId;
        private String menuItemName;
        private int quantity;
        private double unitPrice;

        public long getId() {
            return id;
        }

        public long getMenuItemId() {
            return menuItemId;
        }

        public String getMenuItemName() {
            return menuItemName;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getUnitPrice() {
            return unitPrice;
        }
    }

    public long getId() {
        return id;
    }

    public long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public long getRestaurantId() {
        return restaurantId;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public String getRestaurantAddress() {
        return restaurantAddress;
    }

    public double getRestaurantLat() {
        return restaurantLat;
    }

    public double getRestaurantLng() {
        return restaurantLng;
    }

    public Long getDriverId() {
        return driverId;
    }

    public String getDriverName() {
        return driverName;
    }

    public String getDriverPhone() {
        return driverPhone;
    }

    public String getStatus() {
        return status;
    }

    public double getFoodTotal() {
        return foodTotal;
    }

    public double getDeliveryFee() {
        return deliveryFee;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public double getDeliveryLat() {
        return deliveryLat;
    }

    public double getDeliveryLng() {
        return deliveryLng;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public List<OrderItemDto> getItems() {
        return items;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
