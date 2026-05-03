package com.example.notification.config;

import com.example.notification.dto.NotificationRequest;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Seeds the database with sample notifications on application startup.
 *
 * <p>Active only when the {@code dev} profile is NOT excluded. 
 * Disable by setting {@code spring.profiles.active=prod}.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    @Bean
    @Profile("!prod")
    CommandLineRunner seedData(NotificationService service) {
        return args -> {
            log.info("Seeding sample notification data...");

            service.sendNotification(NotificationRequest.builder()
                    .recipient("alice@example.com")
                    .subject("Welcome to our platform!")
                    .message("Hi Alice, thank you for signing up. Your account is ready.")
                    .channel(NotificationChannel.EMAIL)
                    .build());

            service.sendNotification(NotificationRequest.builder()
                    .recipient("+919876543210")
                    .subject("OTP Verification")
                    .message("Your one-time password is 847291. Valid for 10 minutes.")
                    .channel(NotificationChannel.SMS)
                    .build());

            service.sendNotification(NotificationRequest.builder()
                    .recipient("device-token-abc123")
                    .subject("New Message")
                    .message("You have a new message from Bob. Tap to view.")
                    .channel(NotificationChannel.PUSH)
                    .build());

            service.sendNotification(NotificationRequest.builder()
                    .recipient("bob@example.com")
                    .subject("Your order has shipped")
                    .message("Order #ORD-20240501 is on its way. Track it at company.com/track/ORD-20240501")
                    .channel(NotificationChannel.EMAIL)
                    .build());

            service.sendNotification(NotificationRequest.builder()
                    .recipient("+918765432100")
                    .subject("Payment Confirmation")
                    .message("Payment of ₹2,499 received for Invoice INV-2024-0501. Thank you!")
                    .channel(NotificationChannel.SMS)
                    .build());

            log.info("Sample data seeded successfully.");
        };
    }
}
