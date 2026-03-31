package com.flowpay.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowpay.dto.request.LoginRequest;
import com.flowpay.dto.request.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full-cycle integration test using H2 + Spring Boot test context.
 * Exercises: register → login → JWT auth → dashboard → pool status.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class FlowPayIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    // -------------------------------------------------------
    // Auth flow: register → login → use token
    // -------------------------------------------------------
    @Test
    void register_login_and_accessProtectedEndpoint() throws Exception {
        // 1. Register
        RegisterRequest reg = new RegisterRequest();
        reg.setName("Integration User");
        reg.setEmail("integ@flowpay.com");
        reg.setPhone("9000000001");
        reg.setPassword("Test@1234");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // 2. Login
        LoginRequest login = new LoginRequest();
        login.setEmail("integ@flowpay.com");
        login.setPassword("Test@1234");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        String body = loginResult.getResponse().getContentAsString();
        String token = objectMapper.readTree(body).at("/data/accessToken").asText();
        assertThat(token).isNotBlank();

        // 3. Access protected endpoint with Bearer token
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("integ@flowpay.com"));
    }

    // -------------------------------------------------------
    // Admin login with seeded credentials
    // -------------------------------------------------------
    @Test
    void adminLogin_andAccessAdminEndpoint() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setEmail("admin@flowpay.com");
        login.setPassword("Admin@123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString())
                .at("/data/accessToken").asText();

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // -------------------------------------------------------
    // Pool singleton exists after migration
    // -------------------------------------------------------
    @Test
    void poolStatus_returnsSeededGreenPool() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setEmail("admin@flowpay.com");
        login.setPassword("Admin@123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();

        String token = objectMapper.readTree(result.getResponse().getContentAsString())
                .at("/data/accessToken").asText();

        mockMvc.perform(get("/api/admin/pool/status")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GREEN"))
                .andExpect(jsonPath("$.data.totalCorpus").value(500000.0));
    }

    // -------------------------------------------------------
    // Unauthenticated request is rejected
    // -------------------------------------------------------
    @Test
    void protectedEndpoint_rejectsRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    // -------------------------------------------------------
    // Invalid credentials return 401
    // -------------------------------------------------------
    @Test
    void login_withWrongPassword_returnsUnauthorized() throws Exception {
        LoginRequest login = new LoginRequest();
        login.setEmail("admin@flowpay.com");
        login.setPassword("WrongPassword!");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isUnauthorized());
    }

    // -------------------------------------------------------
    // Swagger UI is accessible without auth
    // -------------------------------------------------------
    @Test
    void swaggerUi_isAccessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
