package com.elmakaoui.notificationservice.controllers;

import com.elmakaoui.notificationservice.entities.Notification;
import com.elmakaoui.notificationservice.services.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
public class NotificationRestController {
    private final NotificationService notificationService;

    public NotificationRestController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // TODO Phase 4: becomes /notifications/me with the customer taken from the token
    @GetMapping("/customer/{customerId}")
    public List<Notification> getByCustomer(@PathVariable Long customerId) {
        return notificationService.getByCustomer(customerId);
    }

    @GetMapping("/customer/{customerId}/unread-count")
    public Map<String, Long> countUnread(@PathVariable Long customerId) {
        return Map.of("count", notificationService.countUnread(customerId));
    }

    @PatchMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id) {
        return notificationService.markAsRead(id);
    }

    @PatchMapping("/customer/{customerId}/read-all")
    public Map<String, Integer> markAllAsRead(@PathVariable Long customerId) {
        return Map.of("updated", notificationService.markAllAsRead(customerId));
    }
}
