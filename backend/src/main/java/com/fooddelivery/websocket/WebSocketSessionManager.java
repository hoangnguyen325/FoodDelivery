package com.fooddelivery.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WebSocketSessionManager {

    private static final Logger log = LoggerFactory.getLogger(WebSocketSessionManager.class);

    private final Map<Long, Set<WebSocketSession>> userSessions = new ConcurrentHashMap<>();
    private final Map<Role, Set<Long>> roleUsers = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public WebSocketSessionManager(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void register(Long userId, Role role, WebSocketSession session) {
        userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(session);
        roleUsers.computeIfAbsent(role, k -> ConcurrentHashMap.newKeySet()).add(userId);
    }

    public void unregister(Long userId, Role role, WebSocketSession session) {
        if (userId == null) {
            return;
        }
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                userSessions.remove(userId);
                if (role != null) {
                    Set<Long> users = roleUsers.get(role);
                    if (users != null) {
                        users.remove(userId);
                    }
                }
            }
        }
    }

    public void sendToUser(Long userId, Object payload) {
        if (userId == null) {
            return;
        }
        Set<WebSocketSession> sessions = userSessions.get(userId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String json = toJson(payload);
        if (json == null) {
            return;
        }
        TextMessage message = new TextMessage(json);
        for (WebSocketSession session : sessions) {
            sendSafe(session, message);
        }
    }

    public void broadcastToRole(Role role, Object payload) {
        Set<Long> users = roleUsers.get(role);
        if (users == null || users.isEmpty()) {
            return;
        }
        for (Long userId : users) {
            sendToUser(userId, payload);
        }
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            log.warn("Failed to serialize WebSocket payload", ex);
            return null;
        }
    }

    private void sendSafe(WebSocketSession session, TextMessage message) {
        if (!session.isOpen()) {
            return;
        }
        synchronized (session) {
            try {
                session.sendMessage(message);
            } catch (IOException ex) {
                log.warn("Failed to send WebSocket message to session {}", session.getId(), ex);
            }
        }
    }
}
