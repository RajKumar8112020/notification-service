package com.example.notification.exception;

/**
 * Thrown when a notification record cannot be found by its ID.
 */
public class NotificationNotFoundException extends RuntimeException {
    public NotificationNotFoundException(String message) {
        super(message);
    }
}
