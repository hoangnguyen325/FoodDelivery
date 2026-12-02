package com.fooddelivery.service;

import com.fooddelivery.dto.OrderEventMessage;
import com.fooddelivery.entity.Order;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.Role;
import com.fooddelivery.websocket.WebSocketSessionManager;
import org.springframework.stereotype.Service;

@Service
public class RealtimeNotificationService {

    private final WebSocketSessionManager sessionManager;

    public RealtimeNotificationService(WebSocketSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public void notifyOrderCreated(Order order) {
        OrderEventMessage event = new OrderEventMessage(
                "NEW_ORDER",
                order.getId(),
                order.getStatus(),
                order.getRestaurant().getId(),
                null,
                "Bạn có đơn hàng mới #" + order.getId()
        );
        sessionManager.sendToUser(order.getRestaurant().getOwner().getId(), event);
    }

    public void notifyOrderStatusChanged(Order order) {
        Long driverId = order.getDriver() != null ? order.getDriver().getId() : null;
        OrderEventMessage event = new OrderEventMessage(
                "ORDER_STATUS_CHANGED",
                order.getId(),
                order.getStatus(),
                order.getRestaurant().getId(),
                driverId,
                "Đơn hàng #" + order.getId() + " chuyển sang trạng thái " + order.getStatus().name()
        );

        sessionManager.sendToUser(order.getCustomer().getId(), event);
        sessionManager.sendToUser(order.getRestaurant().getOwner().getId(), event);

        if (driverId != null) {
            sessionManager.sendToUser(driverId, event);
        }

        if (order.getStatus() == OrderStatus.READY_FOR_PICKUP && driverId == null) {
            OrderEventMessage availableEvent = new OrderEventMessage(
                    "ORDER_AVAILABLE",
                    order.getId(),
                    order.getStatus(),
                    order.getRestaurant().getId(),
                    null,
                    "Có đơn hàng #" + order.getId() + " sẵn sàng nhận giao"
            );
            sessionManager.broadcastToRole(Role.DRIVER, availableEvent);
        }
    }
}
