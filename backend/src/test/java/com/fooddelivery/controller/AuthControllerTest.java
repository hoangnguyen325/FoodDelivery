package com.fooddelivery.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fooddelivery.dto.ChangePasswordRequest;
import com.fooddelivery.dto.ForgotPasswordRequest;
import com.fooddelivery.dto.LoginRequest;
import com.fooddelivery.dto.RegisterRequest;
import com.fooddelivery.dto.ResetPasswordRequest;
import com.fooddelivery.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginAndAccessProfile() throws Exception {
        RegisterRequest register = new RegisterRequest();
        register.setEmail("customer1@example.com");
        register.setPassword("123456");
        register.setFullName("Nguyen Van A");
        register.setPhone("0901234567");
        register.setRole(Role.CUSTOMER);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));

        LoginRequest login = new LoginRequest();
        login.setEmail("customer1@example.com");
        login.setPassword("123456");

        String loginResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResponse).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("customer1@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void forgotPasswordViaPhoneOtpAndChangePassword() throws Exception {
        RegisterRequest register = new RegisterRequest();
        register.setEmail("fakeuser@demo.local");
        register.setPassword("123456");
        register.setFullName("Demo Fake Mail");
        register.setPhone("0988777666");
        register.setRole(Role.DRIVER);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        // 1. Request OTP via registered phone
        ForgotPasswordRequest forgotReq = new ForgotPasswordRequest();
        forgotReq.setPhone("0988777666");

        String forgotJson = mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(forgotReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("fakeuser@demo.local"))
                .andExpect(jsonPath("$.demoOtp").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String otp = objectMapper.readTree(forgotJson).get("demoOtp").asText();

        // 2. Reset password using OTP
        ResetPasswordRequest resetReq = new ResetPasswordRequest();
        resetReq.setPhone("0988777666");
        resetReq.setOtp(otp);
        resetReq.setNewPassword("newpass789");

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isOk());

        // 3. Login with new password & change password while authenticated
        LoginRequest login = new LoginRequest();
        login.setEmail("fakeuser@demo.local");
        login.setPassword("newpass789");

        String loginResp = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String token = objectMapper.readTree(loginResp).get("accessToken").asText();

        ChangePasswordRequest changeReq = new ChangePasswordRequest();
        changeReq.setCurrentPassword("newpass789");
        changeReq.setNewPassword("changed999");

        mockMvc.perform(post("/api/v1/users/me/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changeReq)))
                .andExpect(status().isOk());

        login.setPassword("changed999");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk());
    }
}
