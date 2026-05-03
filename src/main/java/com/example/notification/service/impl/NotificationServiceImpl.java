package com.example.notification.service.impl;

import com.example.notification.channel.NotificationSender;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.dto.NotificationStats;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.exception.NotificationNotFoundException;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Primary implementation of {@link NotificationService}.
 *
 * <p>Uses the Strategy pattern: all {@link NotificationSender} beans are
 * injected and stored in a map keyed by {@link NotificationChannel}.
 * At runtime the correct sender is resolved without any if/else chains.
 */
@Slf4j
@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final Map<NotificationChannel, NotificationSender> senderMap;

    @Value("${notification.default-channel:EMAIL}")
    private NotificationChannel defaultChannel;

    @Value("${notification.retry-attempts:3}")
    private int maxRetryAttempts;

    /**
     * Spring injects every {@link NotificationSender} bean; we build a lookup map.
     */
    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   List<NotificationSender> senders) {
        this.notificationRepository = notificationRepository;
        this.senderMap = senders.stream()
                .collect(Collectors.toMap(NotificationSender::getChannel, s -> s));
        log.info("Registered notification senders: {}", senderMap.keySet());
    }

    // ------------------------------------------------------------------
    // Send
    // ------------------------------------------------------------------

    @Override
    public NotificationResponse sendNotification(NotificationRequest request) {
        NotificationChannel channel = request.getChannel() != null
                ? request.getChannel()
                : defaultChannel;

        log.info("Processing notification request: recipient={}, channel={}, subject={}",
                request.getRecipient(), channel, request.getSubject());

        // 1 — Persist the record immediately (PENDING)
        NotificationRecord record = NotificationRecord.builder()
                .recipient(request.getRecipient())
                .subject(request.getSubject())
                .message(request.getMessage())
                .channel(channel)
                .status(NotificationStatus.PENDING)
                .attemptCount(0)
                .build();

        record = notificationRepository.save(record);
        log.debug("Persisted notification record id={}", record.getId());

        // 2 — Dispatch to the appropriate sender
        NotificationSender sender = senderMap.get(channel);
        if (sender == null) {
            String msg = "No sender configured for channel: " + channel;
            log.error(msg);
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage(msg);
        } else {
            dispatch(sender, record);
        }

        // 3 — Persist the updated status
        record = notificationRepository.save(record);
        log.info("Notification id={} completed with status={}", record.getId(), record.getStatus());

        return toResponse(record);
    }

    // ------------------------------------------------------------------
    // Query
    // ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotificationHistory(Pageable pageable) {
        log.debug("Fetching notification history, page={}", pageable.getPageNumber());
        return notificationRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getNotificationById(Long id) {
        log.debug("Fetching notification by id={}", id);
        return notificationRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByRecipient(String recipient) {
        log.debug("Fetching notifications for recipient={}", recipient);
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(recipient)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotificationsByChannel(NotificationChannel channel, Pageable pageable) {
        return notificationRepository.findByChannelOrderByCreatedAtDesc(channel, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotificationsByStatus(NotificationStatus status, Pageable pageable) {
        return notificationRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> searchNotifications(String query, Pageable pageable) {
        log.debug("Searching notifications with query='{}'", query);
        return notificationRepository.searchNotifications(query, pageable).map(this::toResponse);
    }

    // ------------------------------------------------------------------
    // Retry
    // ------------------------------------------------------------------

    @Override
    public NotificationResponse retryNotification(Long id) {
        NotificationRecord record = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found with id: " + id));

        if (record.getStatus() != NotificationStatus.FAILED) {
            throw new IllegalStateException("Only FAILED notifications can be retried. Current status: " + record.getStatus());
        }
        if (record.getAttemptCount() >= maxRetryAttempts) {
            throw new IllegalStateException("Max retry attempts (" + maxRetryAttempts + ") exceeded for notification id: " + id);
        }

        log.info("Retrying notification id={} (attempt {})", id, record.getAttemptCount() + 1);
        record.setStatus(NotificationStatus.RETRYING);
        record = notificationRepository.save(record);

        NotificationSender sender = senderMap.get(record.getChannel());
        if (sender != null) {
            dispatch(sender, record);
        } else {
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage("No sender for channel: " + record.getChannel());
        }

        record = notificationRepository.save(record);
        return toResponse(record);
    }

    // ------------------------------------------------------------------
    // Stats
    // ------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public NotificationStats getStats() {
        long total = notificationRepository.count();
        long sent   = notificationRepository.countByStatus(NotificationStatus.SENT);
        long failed = notificationRepository.countByStatus(NotificationStatus.FAILED);
        long pending= notificationRepository.countByStatus(NotificationStatus.PENDING);

        Map<String, Long> byChannel = new HashMap<>();
        for (NotificationChannel ch : NotificationChannel.values()) {
            byChannel.put(ch.name(), notificationRepository.countByChannel(ch));
        }

        Map<String, Long> byStatus = new HashMap<>();
        for (NotificationStatus st : NotificationStatus.values()) {
            byStatus.put(st.name(), notificationRepository.countByStatus(st));
        }

        return NotificationStats.builder()
                .totalNotifications(total)
                .sentCount(sent)
                .failedCount(failed)
                .pendingCount(pending)
                .byChannel(byChannel)
                .byStatus(byStatus)
                .build();
    }

    // ------------------------------------------------------------------
    // Private helpers
    // ------------------------------------------------------------------

    /**
     * Calls the sender and updates attempt bookkeeping.
     */
    private void dispatch(NotificationSender sender, NotificationRecord record) {
        record.setAttemptCount(record.getAttemptCount() + 1);
        record.setLastAttemptAt(LocalDateTime.now());
        try {
            boolean success = sender.send(record);
            if (!success && record.getStatus() != NotificationStatus.FAILED) {
                record.setStatus(NotificationStatus.FAILED);
            }
        } catch (Exception ex) {
            log.error("Unexpected error dispatching notification id={}: {}", record.getId(), ex.getMessage(), ex);
            record.setStatus(NotificationStatus.FAILED);
            record.setErrorMessage(ex.getMessage());
        }
    }

    /** Maps a {@link NotificationRecord} to its REST response representation. */
    private NotificationResponse toResponse(NotificationRecord r) {
        String statusMsg = switch (r.getStatus()) {
            case SENT    -> "Notification delivered successfully via " + r.getChannel();
            case FAILED  -> "Delivery failed: " + (r.getErrorMessage() != null ? r.getErrorMessage() : "unknown error");
            case PENDING -> "Notification is pending delivery";
            case RETRYING-> "Notification is being retried";
        };

        return NotificationResponse.builder()
                .id(r.getId())
                .recipient(r.getRecipient())
                .subject(r.getSubject())
                .message(r.getMessage())
                .channel(r.getChannel())
                .status(r.getStatus())
                .errorMessage(r.getErrorMessage())
                .attemptCount(r.getAttemptCount())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .lastAttemptAt(r.getLastAttemptAt())
                .statusMessage(statusMsg)
                .build();
    }
}
