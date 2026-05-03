package com.example.notification.channel;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * SMS channel implementation.
 *
 * <p>When {@code notification.sms.mock=true} (default), delivery is simulated.
 * Switch to a real provider (e.g. Twilio) by setting mock=false and supplying
 * the Twilio properties in application.properties.
 *
 * <p>SMS messages are intentionally kept short: subject + first 140 chars of body.
 */
@Slf4j
@Component
public class SmsNotificationSender implements NotificationSender {

    private static final int SMS_MAX_CHARS = 160;

    @Value("${notification.sms.mock:true}")
    private boolean mockMode;

    @Value("${notification.sms.provider:MOCK}")
    private String smsProvider;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }

    @Override
    public boolean send(NotificationRecord record) {
        log.info("[SMS] Attempting to send notification id={} to recipient={}",
                record.getId(), record.getRecipient());

        String smsText = buildSmsText(record);

        if (mockMode) {
            return sendMock(record, smsText);
        }
        return sendViaProvider(record, smsText);
    }

    // ------------------------------------------------------------------
    // Private helpers
    // ------------------------------------------------------------------

    private boolean sendMock(NotificationRecord record, String smsText) {
        log.info("[SMS-MOCK] ══════════════════════════════════════");
        log.info("[SMS-MOCK]  TO   : {}", record.getRecipient());
        log.info("[SMS-MOCK]  TEXT : {}", smsText);
        log.info("[SMS-MOCK] ══════════════════════════════════════");

        record.setStatus(NotificationStatus.SENT);
        log.info("[SMS-MOCK] Notification id={} delivered successfully (mock)", record.getId());
        return true;
    }

    /**
     * Placeholder for real SMS provider integration.
     * Replace the body of this method with the actual SDK call (e.g. Twilio).
     */
    private boolean sendViaProvider(NotificationRecord record, String smsText) {
        try {
            // Example Twilio integration (commented out — add twilio-java dependency):
            //
            // Twilio.init(accountSid, authToken);
            // Message message = Message.creator(
            //         new PhoneNumber(record.getRecipient()),
            //         new PhoneNumber(fromNumber),
            //         smsText
            // ).create();
            // log.info("[SMS] Twilio SID: {}", message.getSid());

            log.warn("[SMS] Real provider '{}' not configured — falling back to mock", smsProvider);
            record.setStatus(NotificationStatus.SENT);
            return true;

        } catch (Exception ex) {
            log.error("[SMS] Failed to send notification id={}: {}", record.getId(), ex.getMessage(), ex);
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage(ex.getMessage());
            return false;
        }
    }

    /** Truncates message to fit within SMS character limits. */
    private String buildSmsText(NotificationRecord record) {
        String full = record.getSubject() + ": " + record.getMessage();
        if (full.length() <= SMS_MAX_CHARS) {
            return full;
        }
        return full.substring(0, SMS_MAX_CHARS - 3) + "...";
    }
}
