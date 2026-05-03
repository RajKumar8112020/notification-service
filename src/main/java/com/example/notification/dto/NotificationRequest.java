package com.example.notification.dto;

import com.example.notification.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request body for sending a notification.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    /**
     * Recipient identifier:
     * <ul>
     *   <li>EMAIL  → valid email address</li>
     *   <li>SMS    → phone number in E.164 format (e.g. +919876543210)</li>
     *   <li>PUSH   → device / user token</li>
     * </ul>
     */
    @NotBlank(message = "Recipient must not be blank")
    private String recipient;

    @NotBlank(message = "Subject must not be blank")
    @Size(max = 500, message = "Subject must not exceed 500 characters")
    private String subject;

    @NotBlank(message = "Message body must not be blank")
    private String message;

    /**
     * Optional channel override. When null, the default channel from
     * {@code notification.default-channel} in application.properties is used.
     */
    private NotificationChannel channel;
}
