package com.fooddelivery.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.dto.LocationMessage;
import com.fooddelivery.entity.Order;
import com.fooddelivery.entity.User;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.Role;
import com.fooddelivery.repository.OrderRepository;
import com.fooddelivery.repository.UserRepository;
import com.fooddelivery.security.JwtUtil;
import com.fooddelivery.service.TrackingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Component
public class OrderWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderWebSocketHandler.class);
    private static final String ATTR_USER_ID = "userId";
    private static final String ATTR_ROLE = "role";

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final WebSocketSessionManager sessionManager;
    private final TrackingService trackingService;
    private final ObjectMapper objectMapper;

    public OrderWebSocketHandler(
            JwtUtil jwtUtil,
            UserRepository userRepository,
            OrderRepository orderRepository,
            WebSocketSessionManager sessionManager,
            TrackingService trackingService,
            ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.sessionManager = sessionManager;
        this.trackingService = trackingService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = extractToken(session.getUri());
        if (token == null || !jwtUtil.isTokenValid(token)) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Invalid or missing token"));
            return;
        }

        String email = jwtUtil.extractEmail(token);
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !user.isActive()) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("User not found or inactive"));
            return;
        }

        session.getAttributes().put(ATTR_USER_ID, user.getId());
        session.getAttributes().put(ATTR_ROLE, user.getRole());
        sessionManager.register(user.getId(), user.getRole(), session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long userId = (Long) session.getAttributes().get(ATTR_USER_ID);
        Role role = (Role) session.getAttributes().get(ATTR_ROLE);
        if (userId == null || role == null) {
            return;
        }

        try {
            LocationMessage incoming = objectMapper.readValue(message.getPayload(), LocationMessage.class);
            if ("LOCATION_UPDATE".equals(incoming.getType()) && role == Role.DRIVER) {
                handleDriverLocationUpdate(userId, incoming);
            }
        } catch (Exception ex) {
            log.warn("Invalid WebSocket message from user {}: {}", userId, ex.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get(ATTR_USER_ID);
        Role role = (Role) session.getAttributes().get(ATTR_ROLE);
        sessionManager.unregister(userId, role, session);
    }

    private void handleDriverLocationUpdate(Long driverId, LocationMessage incoming) {
        if (incoming.getOrderId() == null || incoming.getLat() == null || incoming.getLng() == null) {
            return;
        }

        Order order = orderRepository.findById(incoming.getOrderId()).orElse(null);
        if (order == null || order.getDriver() == null || !order.getDriver().getId().equals(driverId)) {
            return;
        }

        OrderStatus status = order.getStatus();
        if (status != OrderStatus.READY_FOR_PICKUP
                && status != OrderStatus.PICKED_UP
                && status != OrderStatus.DELIVERING) {
            return;
        }

        LocationMessage broadcast = trackingService.updateDriverLocation(
                order.getId(),
                driverId,
                incoming.getLat(),
                incoming.getLng()
        );
        sessionManager.sendToUser(order.getCustomer().getId(), broadcast);
    }

    private String extractToken(URI uri) {
        if (uri == null) {
            return null;
        }
        return UriComponentsBuilder.fromUri(uri)
                .build()
                .getQueryParams()
                .getFirst("token");
    }
}
