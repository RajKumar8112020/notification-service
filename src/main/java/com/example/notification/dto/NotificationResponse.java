package com.example.notification.dto;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response body returned after a notification send attempt.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private Long id;
    private String recipient;
    private String subject;
    private String message;
    private NotificationChannel channel;
    private NotificationStatus status;
    private String errorMessage;
    private int attemptCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastAttemptAt;

    /** Human-readable summary for the API consumer */
    private String statusMessage;
}
