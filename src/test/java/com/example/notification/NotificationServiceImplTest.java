package com.example.notification;

import com.example.notification.channel.EmailNotificationSender;
import com.example.notification.channel.SmsNotificationSender;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.dto.NotificationStats;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.exception.NotificationNotFoundException;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService Unit Tests")
class NotificationServiceImplTest {

    @Mock private NotificationRepository repository;
    @Mock private EmailNotificationSender emailSender;
    @Mock private SmsNotificationSender smsSender;

    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        when(emailSender.getChannel()).thenReturn(NotificationChannel.EMAIL);
        when(smsSender.getChannel()).thenReturn(NotificationChannel.SMS);

        service = new NotificationServiceImpl(repository, List.of(emailSender, smsSender));
        ReflectionTestUtils.setField(service, "defaultChannel", NotificationChannel.EMAIL);
        ReflectionTestUtils.setField(service, "maxRetryAttempts", 3);
    }

    // ------------------------------------------------------------------
    // sendNotification
    // ------------------------------------------------------------------

    @Test
    @DisplayName("sendNotification() — EMAIL channel succeeds")
    void sendNotification_emailSuccess() {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("test@example.com")
                .subject("Test Subject")
                .message("Test message body")
                .channel(NotificationChannel.EMAIL)
                .build();

        NotificationRecord saved = buildRecord(1L, NotificationChannel.EMAIL, NotificationStatus.PENDING);
        NotificationRecord updated = buildRecord(1L, NotificationChannel.EMAIL, NotificationStatus.SENT);

        when(repository.save(any())).thenReturn(saved).thenReturn(updated);
        when(emailSender.send(any())).thenAnswer(inv -> {
            NotificationRecord r = inv.getArgument(0);
            r.setStatus(NotificationStatus.SENT);
            return true;
        });

        NotificationResponse response = service.sendNotification(req);

        assertThat(response).isNotNull();
        verify(emailSender, times(1)).send(any());
        verify(repository, times(2)).save(any());
    }

    @Test
    @DisplayName("sendNotification() — SMS channel succeeds")
    void sendNotification_smsSuccess() {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("+919876543210")
                .subject("OTP")
                .message("Your OTP is 123456")
                .channel(NotificationChannel.SMS)
                .build();

        NotificationRecord saved = buildRecord(2L, NotificationChannel.SMS, NotificationStatus.PENDING);
        when(repository.save(any())).thenReturn(saved);
        when(smsSender.send(any())).thenAnswer(inv -> {
            NotificationRecord r = inv.getArgument(0);
            r.setStatus(NotificationStatus.SENT);
            return true;
        });

        service.sendNotification(req);

        verify(smsSender, times(1)).send(any());
    }

    @Test
    @DisplayName("sendNotification() — uses default channel when none specified")
    void sendNotification_usesDefaultChannel() {
        NotificationRequest req = NotificationRequest.builder()
                .recipient("test@example.com")
                .subject("Default channel test")
                .message("Body")
                .channel(null)     // intentionally omitted
                .build();

        NotificationRecord saved = buildRecord(3L, NotificationChannel.EMAIL, NotificationStatus.PENDING);
        when(repository.save(any())).thenReturn(saved);
        when(emailSender.send(any())).thenReturn(true);

        service.sendNotification(req);

        verify(emailSender, times(1)).send(any());
        verify(smsSender, never()).send(any());
    }

    // ------------------------------------------------------------------
    // getNotificationById
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getNotificationById() — returns response when found")
    void getById_found() {
        NotificationRecord record = buildRecord(5L, NotificationChannel.EMAIL, NotificationStatus.SENT);
        when(repository.findById(5L)).thenReturn(Optional.of(record));

        NotificationResponse response = service.getNotificationById(5L);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    @DisplayName("getNotificationById() — throws NotificationNotFoundException when missing")
    void getById_notFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getNotificationById(99L))
                .isInstanceOf(NotificationNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------
    // retryNotification
    // ------------------------------------------------------------------

    @Test
    @DisplayName("retryNotification() — succeeds for FAILED notification")
    void retry_failedNotification() {
        NotificationRecord failed = buildRecord(6L, NotificationChannel.EMAIL, NotificationStatus.FAILED);
        failed.setAttemptCount(1);

        when(repository.findById(6L)).thenReturn(Optional.of(failed));
        when(repository.save(any())).thenReturn(failed);
        when(emailSender.send(any())).thenAnswer(inv -> {
            NotificationRecord r = inv.getArgument(0);
            r.setStatus(NotificationStatus.SENT);
            return true;
        });

        NotificationResponse response = service.retryNotification(6L);
        assertThat(response).isNotNull();
        verify(emailSender, times(1)).send(any());
    }

    @Test
    @DisplayName("retryNotification() — throws when notification is not FAILED")
    void retry_nonFailedThrows() {
        NotificationRecord sent = buildRecord(7L, NotificationChannel.EMAIL, NotificationStatus.SENT);
        when(repository.findById(7L)).thenReturn(Optional.of(sent));

        assertThatThrownBy(() -> service.retryNotification(7L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FAILED");
    }

    // ------------------------------------------------------------------
    // getStats
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getStats() — returns aggregated stats")
    void getStats_returnsData() {
        when(repository.count()).thenReturn(10L);
        when(repository.countByStatus(NotificationStatus.SENT)).thenReturn(7L);
        when(repository.countByStatus(NotificationStatus.FAILED)).thenReturn(2L);
        when(repository.countByStatus(NotificationStatus.PENDING)).thenReturn(1L);
        when(repository.countByStatus(NotificationStatus.RETRYING)).thenReturn(0L);
        when(repository.countByChannel(any())).thenReturn(0L);

        NotificationStats stats = service.getStats();

        assertThat(stats.getTotalNotifications()).isEqualTo(10L);
        assertThat(stats.getSentCount()).isEqualTo(7L);
        assertThat(stats.getFailedCount()).isEqualTo(2L);
    }

    // ------------------------------------------------------------------
    // getNotificationHistory
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getNotificationHistory() — returns paginated results")
    void getHistory_paginated() {
        List<NotificationRecord> records = List.of(
                buildRecord(1L, NotificationChannel.EMAIL, NotificationStatus.SENT),
                buildRecord(2L, NotificationChannel.SMS, NotificationStatus.SENT)
        );
        Page<NotificationRecord> page = new PageImpl<>(records);
        when(repository.findAll(any(PageRequest.class))).thenReturn(page);

        Page<NotificationResponse> result = service.getNotificationHistory(PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private NotificationRecord buildRecord(Long id, NotificationChannel channel, NotificationStatus status) {
        return NotificationRecord.builder()
                .id(id)
                .recipient("test@example.com")
                .subject("Test Subject")
                .message("Test message")
                .channel(channel)
                .status(status)
                .attemptCount(0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
