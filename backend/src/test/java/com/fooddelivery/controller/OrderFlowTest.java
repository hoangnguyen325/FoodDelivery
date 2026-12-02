package com.fooddelivery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.dto.*;
import com.fooddelivery.enums.OrderStatus;
import com.fooddelivery.enums.PaymentMethod;
import com.fooddelivery.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullOrderLifecycleAcrossThreeRoles() throws Exception {
        // 1. Register Restaurant Owner, Customer, Driver
        String restaurantToken = registerUser("owner@quanngon.vn", "Owner Quan", Role.RESTAURANT, "Quán Ngon");
        String customerToken = registerUser("khach@gmail.com", "Khách Hàng", Role.CUSTOMER, null);
        String driverToken = registerUser("taixe@gmail.com", "Tài Xế", Role.DRIVER, null);

        // 2. Restaurant Owner gets profile & adds menu item
        String profileRes = mockMvc.perform(get("/api/v1/restaurant/profile")
                        .header("Authorization", "Bearer " + restaurantToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long restaurantId = objectMapper.readTree(profileRes).get("id").asLong();

        MenuItemRequest menuReq = new MenuItemRequest();
        menuReq.setName("Cơm tấm sườn bì");
        menuReq.setDescription("Sườn nướng mật ong");
        menuReq.setPrice(new BigDecimal("45000"));
        menuReq.setAvailable(true);

        String itemRes = mockMvc.perform(post("/api/v1/restaurant/menu")
                        .header("Authorization", "Bearer " + restaurantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(menuReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cơm tấm sườn bì"))
                .andReturn().getResponse().getContentAsString();
        Long menuItemId = objectMapper.readTree(itemRes).get("id").asLong();

        // 3. Customer searches restaurant & places order
        mockMvc.perform(get("/api/v1/restaurants").param("keyword", "Ngon"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(restaurantId));

        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setRestaurantId(restaurantId);
        orderReq.setDeliveryAddress("123 Nguyễn Văn Cừ, Q5");
        orderReq.setDeliveryLat(10.758);
        orderReq.setDeliveryLng(106.682);
        orderReq.setPaymentMethod(PaymentMethod.CASH);
        CreateOrderRequest.OrderItemInput itemInput = new CreateOrderRequest.OrderItemInput();
        itemInput.setMenuItemId(menuItemId);
        itemInput.setQuantity(2);
        orderReq.setItems(List.of(itemInput));

        String orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.foodTotal").value(90000))
                .andReturn().getResponse().getContentAsString();
        Long orderId = objectMapper.readTree(orderRes).get("id").asLong();

        // 4. Customer cannot call restaurant endpoint (403 Forbidden)
        UpdateOrderStatusRequest confirmReq = new UpdateOrderStatusRequest();
        confirmReq.setStatus(OrderStatus.CONFIRMED);
        mockMvc.perform(patch("/api/v1/restaurant/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isForbidden());

        // 5. Restaurant confirms & marks READY_FOR_PICKUP
        mockMvc.perform(patch("/api/v1/restaurant/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + restaurantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        UpdateOrderStatusRequest readyReq = new UpdateOrderStatusRequest();
        readyReq.setStatus(OrderStatus.READY_FOR_PICKUP);
        mockMvc.perform(patch("/api/v1/restaurant/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + restaurantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(readyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY_FOR_PICKUP"));

        // 6. Driver sees available order, accepts, picks up, delivers, completes
        mockMvc.perform(get("/api/v1/driver/orders/available")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId));

        mockMvc.perform(post("/api/v1/driver/orders/" + orderId + "/accept")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").isNotEmpty());

        for (OrderStatus nextStatus : List.of(OrderStatus.PICKED_UP, OrderStatus.DELIVERING, OrderStatus.COMPLETED)) {
            UpdateOrderStatusRequest statusReq = new UpdateOrderStatusRequest();
            statusReq.setStatus(nextStatus);
            mockMvc.perform(patch("/api/v1/driver/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + driverToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(statusReq)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(nextStatus.name()));
        }

        // 7. Customer reviews completed order
        ReviewRequest reviewReq = new ReviewRequest();
        reviewReq.setRating(5);
        reviewReq.setComment("Đồ ăn ngon, giao nhanh!");
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/reviews")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));
    }

    private String registerUser(String email, String fullName, Role role, String restaurantName) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setEmail(email);
        req.setPassword("123456");
        req.setFullName(fullName);
        req.setPhone("0909000111");
        req.setRole(role);
        req.setRestaurantName(restaurantName);

        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.get("accessToken").asText();
    }
}
