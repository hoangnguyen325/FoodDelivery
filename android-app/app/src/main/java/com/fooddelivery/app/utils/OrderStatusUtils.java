package com.fooddelivery.app.utils;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.model.OrderDto;

/**
 * Helper formatting order statuses, payment methods, and item summaries consistently across UI screens.
 */
public final class OrderStatusUtils {

    private OrderStatusUtils() {
    }

    public static String formatStatus(String status) {
        if (status == null) {
            return "Không xác định";
        }
        switch (status) {
            case "PENDING":
                return "Chờ xác nhận";
            case "CONFIRMED":
                return "Đang chuẩn bị";
            case "READY_FOR_PICKUP":
                return "Chờ tài xế";
            case "PICKED_UP":
                return "Đã lấy hàng";
            case "DELIVERING":
                return "Đang giao";
            case "COMPLETED":
                return "Hoàn tất";
            case "CANCELLED":
                return "Đã hủy";
            default:
                return status;
        }
    }

    public static int getStatusColor(Context context, String status) {
        int colorRes = R.color.primary;
        if ("COMPLETED".equals(status)) {
            colorRes = R.color.success;
        } else if ("CANCELLED".equals(status)) {
            colorRes = R.color.error;
        } else if ("PENDING".equals(status) || "READY_FOR_PICKUP".equals(status)) {
            colorRes = R.color.warning;
        }
        return ContextCompat.getColor(context, colorRes);
    }

    public static String formatPaymentMethod(String method) {
        if ("MOCK_ONLINE".equals(method)) {
            return "Thanh toán Online (Giả lập)";
        }
        return "Tiền mặt (COD)";
    }

    public static String formatItemsSummary(OrderDto order) {
        if (order == null || order.getItems() == null || order.getItems().isEmpty()) {
            return "Không có thông tin món ăn";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < order.getItems().size(); i++) {
            OrderDto.OrderItemDto item = order.getItems().get(i);
            if (i > 0) {
                sb.append("\n");
            }
            sb.append("• ")
                    .append(item.getMenuItemName())
                    .append(" x")
                    .append(item.getQuantity())
                    .append(" (")
                    .append(CurrencyUtils.formatVnd(item.getUnitPrice()))
                    .append(")");
        }
        return sb.toString();
    }
}
