package com.example.notification.channel;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;

/**
 * Strategy interface for notification channel implementations.
 *
 * <p>Each concrete channel (Email, SMS, Push …) implements this interface.
 * The {@link com.example.notification.service.impl.NotificationServiceImpl}
 * selects the correct implementation at runtime based on the requested channel.
 */
public interface NotificationSender {

    /**
     * Returns the channel type this sender handles.
     */
    NotificationChannel getChannel();

    /**
     * Sends the notification described by {@code record}.
     *
     * <p>Implementations MUST update {@code record.status} and
     * {@code record.errorMessage} before returning.
     *
     * @param record the notification record to process (already persisted)
     * @return {@code true} if delivery succeeded, {@code false} otherwise
     */
    boolean send(NotificationRecord record);
}
