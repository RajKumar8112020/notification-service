package com.example.notification.repository;

import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationRecord;
import com.example.notification.entity.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Spring Data JPA repository for notification history.
 */
@Repository
public interface NotificationRepository extends JpaRepository<NotificationRecord, Long> {

    /** Find all notifications for a specific recipient */
    List<NotificationRecord> findByRecipientOrderByCreatedAtDesc(String recipient);

    /** Find by channel */
    Page<NotificationRecord> findByChannelOrderByCreatedAtDesc(NotificationChannel channel, Pageable pageable);

    /** Find by status */
    Page<NotificationRecord> findByStatusOrderByCreatedAtDesc(NotificationStatus status, Pageable pageable);

    /** Find by channel and status */
    List<NotificationRecord> findByChannelAndStatus(NotificationChannel channel, NotificationStatus status);

    /** Count notifications by status */
    long countByStatus(NotificationStatus status);

    /** Count notifications by channel */
    long countByChannel(NotificationChannel channel);

    /** Find notifications sent after a given date */
    List<NotificationRecord> findByCreatedAtAfterOrderByCreatedAtDesc(LocalDateTime since);

    /** Full-text style search across recipient and message */
    @Query("SELECT n FROM NotificationRecord n WHERE " +
           "LOWER(n.recipient) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(n.subject) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<NotificationRecord> searchNotifications(@Param("query") String query, Pageable pageable);

    /** Summary statistics query */
    @Query("SELECT n.channel, n.status, COUNT(n) FROM NotificationRecord n GROUP BY n.channel, n.status")
    List<Object[]> getChannelStatusSummary();
}
