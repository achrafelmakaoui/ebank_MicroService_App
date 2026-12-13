package com.elmakaoui.notificationservice.controllers;

import com.elmakaoui.notificationservice.entities.Notification;
import com.elmakaoui.notificationservice.services.NotificationService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    @GetMapping("/me")
    public List<Notification> getMine(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getByCustomer(customerId(jwt));
    }

    @GetMapping("/me/unread-count")
    public Map<String, Long> countUnread(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", notificationService.countUnread(customerId(jwt)));
    }

    @PatchMapping("/{id}/read")
    public Notification markAsRead(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return notificationService.markAsRead(id, customerId(jwt));
    }

    @PatchMapping("/me/read-all")
    public Map<String, Integer> markAllAsRead(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("updated", notificationService.markAllAsRead(customerId(jwt)));
    }

    private Long customerId(Jwt jwt) {
        if (jwt.getClaim("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new AccessDeniedException("This user is not linked to a bank customer");
    }
}
