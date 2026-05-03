package com.example.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Aggregated statistics returned by the stats endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStats {

    private long totalNotifications;
    private long sentCount;
    private long failedCount;
    private long pendingCount;

    /** Breakdown by channel name */
    private Map<String, Long> byChannel;

    /** Breakdown by status name */
    private Map<String, Long> byStatus;
}
