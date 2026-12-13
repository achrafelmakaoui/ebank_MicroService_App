package com.elmakaoui.notificationservice.exceptions;

public class NotificationNotFoundException extends RuntimeException {
    public NotificationNotFoundException(Long id) {
        super("Notification " + id + " not found");
    }
}
