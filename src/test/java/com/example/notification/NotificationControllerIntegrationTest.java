package com.example.notification;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Notification REST API Integration Tests")
class NotificationControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private static final String BASE = "/api/v1/notifications";

    @Test
    @DisplayName("POST /send — email notification returns 201")
    void sendEmailNotification() throws Exception {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("integration@example.com")
                .subject("Integration Test Email")
                .message("This is an integration test message via email.")
                .channel(NotificationChannel.EMAIL)
                .build();

        mockMvc.perform(post(BASE + "/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value(NotificationStatus.SENT.name()))
                .andExpect(jsonPath("$.data.channel").value(NotificationChannel.EMAIL.name()))
                .andExpect(jsonPath("$.data.recipient").value("integration@example.com"));
    }

    @Test
    @DisplayName("POST /send — SMS notification returns 201")
    void sendSmsNotification() throws Exception {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("+919999999999")
                .subject("SMS Test")
                .message("Integration test SMS message.")
                .channel(NotificationChannel.SMS)
                .build();

        mockMvc.perform(post(BASE + "/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.channel").value("SMS"))
                .andExpect(jsonPath("$.data.status").value("SENT"));
    }

    @Test
    @DisplayName("POST /send — validation failure returns 400")
    void sendNotification_validationFails() throws Exception {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("")          // blank → should fail
                .subject("Test")
                .message("Body")
                .build();

        mockMvc.perform(post(BASE + "/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /history — returns paginated list")
    void getHistory() throws Exception {
        mockMvc.perform(get(BASE + "/history")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @DisplayName("GET /{id} — returns 404 for unknown id")
    void getById_notFound() throws Exception {
        mockMvc.perform(get(BASE + "/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /stats — returns statistics payload")
    void getStats() throws Exception {
        mockMvc.perform(get(BASE + "/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalNotifications").isNumber())
                .andExpect(jsonPath("$.data.sentCount").isNumber())
                .andExpect(jsonPath("$.data.byChannel").isMap());
    }

    @Test
    @DisplayName("GET /channel/EMAIL — filters by channel")
    void getByChannel() throws Exception {
        mockMvc.perform(get(BASE + "/channel/EMAIL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @DisplayName("GET /search — returns matching notifications")
    void searchNotifications() throws Exception {
        mockMvc.perform(get(BASE + "/search").param("query", "example"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
