package com.example.notification.channel;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Push notification channel implementation.
 *
 * <p>Simulates push delivery in mock mode. Extend with Firebase Cloud Messaging
 * (FCM) or Apple Push Notification service (APNs) for production use.
 */
@Slf4j
@Component
public class PushNotificationSender implements NotificationSender {

    @Value("${notification.push.mock:true}")
    private boolean mockMode;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public boolean send(NotificationRecord record) {
        log.info("[PUSH] Attempting to send notification id={} to device token={}",
                record.getId(), record.getRecipient());

        if (mockMode) {
            return sendMock(record);
        }
        return sendViaFcm(record);
    }

    // ------------------------------------------------------------------
    // Private helpers
    // ------------------------------------------------------------------

    private boolean sendMock(NotificationRecord record) {
        log.info("[PUSH-MOCK] ══════════════════════════════════════");
        log.info("[PUSH-MOCK]  DEVICE  : {}", record.getRecipient());
        log.info("[PUSH-MOCK]  TITLE   : {}", record.getSubject());
        log.info("[PUSH-MOCK]  BODY    : {}", record.getMessage());
        log.info("[PUSH-MOCK] ══════════════════════════════════════");

        record.setStatus(NotificationStatus.SENT);
        log.info("[PUSH-MOCK] Notification id={} delivered successfully (mock)", record.getId());
        return true;
    }

    /**
     * Placeholder for FCM integration.
     * Add firebase-admin dependency and replace with real FCM call.
     */
    private boolean sendViaFcm(NotificationRecord record) {
        try {
            // FirebaseApp.initializeApp(options);
            // Message message = Message.builder()
            //         .setToken(record.getRecipient())
            //         .setNotification(Notification.builder()
            //                 .setTitle(record.getSubject())
            //                 .setBody(record.getMessage())
            //                 .build())
            //         .build();
            // String response = FirebaseMessaging.getInstance().send(message);

            log.warn("[PUSH] FCM not configured — falling back to mock");
            record.setStatus(NotificationStatus.SENT);
            return true;

        } catch (Exception ex) {
            log.error("[PUSH] Failed to send notification id={}: {}", record.getId(), ex.getMessage(), ex);
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage(ex.getMessage());
            return false;
        }
    }
}
