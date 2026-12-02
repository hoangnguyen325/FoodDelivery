package com.fooddelivery.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.dto.*;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.PaymentMethod;
import com.fooddelivery.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketFlowTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void driverSendsLiveLocationAndCustomerReceivesViaWebSocket() throws Exception {
        String ownerToken = register("ws_owner@quan.vn", "Owner WS", Role.RESTAURANT, "Quán WS");
        String customerToken = register("ws_customer@gmail.com", "Customer WS", Role.CUSTOMER, null);
        String driverToken = register("ws_driver@gmail.com", "Driver WS", Role.DRIVER, null);

        Long restaurantId = getRestaurantId(ownerToken);
        Long menuItemId = addMenuItem(ownerToken);
        Long orderId = createOrder(customerToken, restaurantId, menuItemId);

        updateRestaurantOrderStatus(ownerToken, orderId, OrderStatus.CONFIRMED);
        updateRestaurantOrderStatus(ownerToken, orderId, OrderStatus.READY_FOR_PICKUP);

        HttpHeaders driverHeaders = authHeaders(driverToken);
        restTemplate.postForEntity(
                "/api/v1/driver/orders/" + orderId + "/accept",
                new HttpEntity<>(driverHeaders),
                String.class
        );
        updateDriverOrderStatus(driverToken, orderId, OrderStatus.PICKED_UP);

        CompletableFuture<String> customerReceived = new CompletableFuture<>();
        StandardWebSocketClient client = new StandardWebSocketClient();

        WebSocketSession customerSession = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                if (message.getPayload().contains("DRIVER_LOCATION")) {
                    customerReceived.complete(message.getPayload());
                }
            }
        }, "ws://localhost:" + port + "/ws?token=" + customerToken).get(5, TimeUnit.SECONDS);

        WebSocketSession driverSession = client.execute(new TextWebSocketHandler() {},
                "ws://localhost:" + port + "/ws?token=" + driverToken).get(5, TimeUnit.SECONDS);

        LocationMessage update = new LocationMessage();
        update.setType("LOCATION_UPDATE");
        update.setOrderId(orderId);
        update.setLat(10.771234);
        update.setLng(106.698765);

        driverSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(update)));

        String payload = customerReceived.get(5, TimeUnit.SECONDS);
        JsonNode node = objectMapper.readTree(payload);
        assertThat(node.get("type").asText()).isEqualTo("DRIVER_LOCATION");
        assertThat(node.get("orderId").asLong()).isEqualTo(orderId);
        assertThat(node.get("lat").asDouble()).isEqualTo(10.771234);
        assertThat(node.get("lng").asDouble()).isEqualTo(106.698765);

        customerSession.close();
        driverSession.close();
    }

    private String register(String email, String fullName, Role role, String restaurantName) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setEmail(email);
        req.setPassword("123456");
        req.setFullName(fullName);
        req.setPhone("0909111222");
        req.setRole(role);
        req.setRestaurantName(restaurantName);
        ResponseEntity<String> res = restTemplate.postForEntity("/api/v1/auth/register", req, String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return objectMapper.readTree(res.getBody()).get("accessToken").asText();
    }

    private Long getRestaurantId(String ownerToken) throws Exception {
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/v1/restaurant/profile",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(ownerToken)),
                String.class
        );
        return objectMapper.readTree(res.getBody()).get("id").asLong();
    }

    private Long addMenuItem(String ownerToken) throws Exception {
        MenuItemRequest req = new MenuItemRequest();
        req.setName("Phở bò");
        req.setPrice(new BigDecimal("50000"));
        req.setAvailable(true);
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/v1/restaurant/menu",
                HttpMethod.POST,
                new HttpEntity<>(req, authHeaders(ownerToken)),
                String.class
        );
        return objectMapper.readTree(res.getBody()).get("id").asLong();
    }

    private Long createOrder(String customerToken, Long restaurantId, Long menuItemId) throws Exception {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setRestaurantId(restaurantId);
        req.setDeliveryAddress("10 Lê Lợi");
        req.setDeliveryLat(10.77);
        req.setDeliveryLng(106.70);
        req.setPaymentMethod(PaymentMethod.CASH);
        CreateOrderRequest.OrderItemInput item = new CreateOrderRequest.OrderItemInput();
        item.setMenuItemId(menuItemId);
        item.setQuantity(1);
        req.setItems(List.of(item));
        ResponseEntity<String> res = restTemplate.exchange(
                "/api/v1/orders",
                HttpMethod.POST,
                new HttpEntity<>(req, authHeaders(customerToken)),
                String.class
        );
        return objectMapper.readTree(res.getBody()).get("id").asLong();
    }

    private void updateRestaurantOrderStatus(String ownerToken, Long orderId, OrderStatus status) {
        UpdateOrderStatusRequest req = new UpdateOrderStatusRequest();
        req.setStatus(status);
        restTemplate.exchange(
                "/api/v1/restaurant/orders/" + orderId + "/status",
                HttpMethod.PATCH,
                new HttpEntity<>(req, authHeaders(ownerToken)),
                String.class
        );
    }

    private void updateDriverOrderStatus(String driverToken, Long orderId, OrderStatus status) {
        UpdateOrderStatusRequest req = new UpdateOrderStatusRequest();
        req.setStatus(status);
        restTemplate.exchange(
                "/api/v1/driver/orders/" + orderId + "/status",
                HttpMethod.PATCH,
                new HttpEntity<>(req, authHeaders(driverToken)),
                String.class
        );
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
