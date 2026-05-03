package com.example.notification.controller;

import com.example.notification.dto.ApiResponse;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationResponse;
import com.example.notification.dto.NotificationStats;
import com.example.notification.entity.NotificationChannel;
import com.example.notification.entity.NotificationStatus;
import com.example.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller exposing all notification endpoints.
 *
 * <p>Base path: {@code /api/v1/notifications}
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification API", description = "Send notifications and query history")
public class NotificationController {

    private final NotificationService notificationService;

    // ================================================================
    // SEND
    // ================================================================

    @PostMapping("/send")
    @Operation(summary = "Send a notification",
               description = "Delivers a notification via the specified channel (EMAIL, SMS, PUSH). " +
                             "Defaults to the application's configured default channel when omitted.")
    public ResponseEntity<ApiResponse<NotificationResponse>> sendNotification(
            @Valid @RequestBody NotificationRequest request) {

        log.info("REST POST /send | recipient={}, channel={}",
                request.getRecipient(), request.getChannel());

        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Notification processed successfully"));
    }

    // ================================================================
    // HISTORY
    // ================================================================

    @GetMapping("/history")
    @Operation(summary = "Get full notification history (paginated)")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getHistory(
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")             @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Sort field")            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction")        @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<NotificationResponse> historyPage = notificationService.getNotificationHistory(pageable);

        return ResponseEntity.ok(ApiResponse.success(historyPage,
                "Fetched " + historyPage.getTotalElements() + " notification records"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single notification record by ID")
    public ResponseEntity<ApiResponse<NotificationResponse>> getById(
            @PathVariable Long id) {

        log.debug("REST GET /{}", id);
        NotificationResponse response = notificationService.getNotificationById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Notification found"));
    }

    @GetMapping("/recipient/{recipient}")
    @Operation(summary = "Get all notifications for a recipient")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getByRecipient(
            @PathVariable String recipient) {

        log.debug("REST GET /recipient/{}", recipient);
        List<NotificationResponse> list = notificationService.getNotificationsByRecipient(recipient);
        return ResponseEntity.ok(ApiResponse.success(list,
                "Found " + list.size() + " notifications for recipient: " + recipient));
    }

    @GetMapping("/channel/{channel}")
    @Operation(summary = "Get notifications filtered by channel")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getByChannel(
            @PathVariable NotificationChannel channel,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> result = notificationService.getNotificationsByChannel(channel, pageable);
        return ResponseEntity.ok(ApiResponse.success(result,
                "Notifications for channel: " + channel));
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Get notifications filtered by status")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getByStatus(
            @PathVariable NotificationStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> result = notificationService.getNotificationsByStatus(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(result,
                "Notifications with status: " + status));
    }

    @GetMapping("/search")
    @Operation(summary = "Search notifications by keyword (recipient or subject)")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> result = notificationService.searchNotifications(query, pageable);
        return ResponseEntity.ok(ApiResponse.success(result,
                "Search results for: " + query));
    }

    // ================================================================
    // RETRY
    // ================================================================

    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry a failed notification")
    public ResponseEntity<ApiResponse<NotificationResponse>> retry(@PathVariable Long id) {
        log.info("REST POST /{}/retry", id);
        NotificationResponse response = notificationService.retryNotification(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Retry attempted for notification id: " + id));
    }

    // ================================================================
    // STATS
    // ================================================================

    @GetMapping("/stats")
    @Operation(summary = "Get aggregated notification statistics")
    public ResponseEntity<ApiResponse<NotificationStats>> getStats() {
        NotificationStats stats = notificationService.getStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Notification statistics"));
    }
}
