package com.example.notification.channel;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Email channel implementation.
 *
 * <p>When {@code notification.email.mock=true} (default for development),
 * delivery is simulated and no real SMTP call is made.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailNotificationSender implements NotificationSender {

    private final JavaMailSender mailSender;

    @Value("${notification.email.mock:true}")
    private boolean mockMode;

    @Value("${notification.email.from:noreply@company.com}")
    private String fromAddress;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean send(NotificationRecord record) {
        log.info("[EMAIL] Attempting to send notification id={} to recipient={}",
                record.getId(), record.getRecipient());

        if (mockMode) {
            return sendMock(record);
        }
        return sendReal(record);
    }

    // ------------------------------------------------------------------
    // Private helpers
    // ------------------------------------------------------------------

    private boolean sendMock(NotificationRecord record) {
        log.info("[EMAIL-MOCK] ══════════════════════════════════════");
        log.info("[EMAIL-MOCK]  FROM    : {}", fromAddress);
        log.info("[EMAIL-MOCK]  TO      : {}", record.getRecipient());
        log.info("[EMAIL-MOCK]  SUBJECT : {}", record.getSubject());
        log.info("[EMAIL-MOCK]  BODY    : {}", record.getMessage());
        log.info("[EMAIL-MOCK] ══════════════════════════════════════");

        record.setStatus(NotificationStatus.SENT);
        log.info("[EMAIL-MOCK] Notification id={} delivered successfully (mock)", record.getId());
        return true;
    }

    private boolean sendReal(NotificationRecord record) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(fromAddress);
            mail.setTo(record.getRecipient());
            mail.setSubject(record.getSubject());
            mail.setText(buildEmailBody(record));

            mailSender.send(mail);

            record.setStatus(NotificationStatus.SENT);
            log.info("[EMAIL] Notification id={} sent successfully via SMTP", record.getId());
            return true;

        } catch (MailException ex) {
            log.error("[EMAIL] Failed to send notification id={}: {}", record.getId(), ex.getMessage(), ex);
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage(ex.getMessage());
            return false;
        }
    }

    private String buildEmailBody(NotificationRecord record) {
        return String.format("""
                Dear %s,
                
                %s
                
                ---
                This is an automated message from the Notification Service.
                Please do not reply to this email.
                """, record.getRecipient(), record.getMessage());
    }
}
