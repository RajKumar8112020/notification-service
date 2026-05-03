package com.example.notification.service;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.dto.NotificationStats;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Core service contract for the notification system.
 */
public interface NotificationService {

    /**
     * Send a notification via the channel specified in the request,
     * falling back to the configured default channel when none is provided.
     *
     * @param request notification details
     * @return result record with status
     */
    NotificationResponse sendNotification(NotificationRequest request);

    /**
     * Retrieve the full history (paginated).
     */
    Page<NotificationResponse> getNotificationHistory(Pageable pageable);

    /**
     * Retrieve a single notification record by its database ID.
     */
    NotificationResponse getNotificationById(Long id);

    /**
     * Retrieve all notifications for a given recipient.
     */
    List<NotificationResponse> getNotificationsByRecipient(String recipient);

    /**
     * Retrieve notifications filtered by channel (paginated).
     */
    Page<NotificationResponse> getNotificationsByChannel(NotificationChannel channel, Pageable pageable);

    /**
     * Retrieve notifications filtered by status (paginated).
     */
    Page<NotificationResponse> getNotificationsByStatus(NotificationStatus status, Pageable pageable);

    /**
     * Search notifications by keyword (matches recipient or subject).
     */
    Page<NotificationResponse> searchNotifications(String query, Pageable pageable);

    /**
     * Retry a previously failed notification.
     */
    NotificationResponse retryNotification(Long id);

    /**
     * Get aggregated delivery statistics.
     */
    NotificationStats getStats();
}
