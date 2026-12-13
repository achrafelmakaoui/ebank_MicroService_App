package com.elmakaoui.notificationservice.services;

import com.elmakaoui.notificationservice.entities.Notification;
import com.elmakaoui.notificationservice.enums.NotificationType;
import com.elmakaoui.notificationservice.events.CreditEvent;
import com.elmakaoui.notificationservice.exceptions.NotificationNotFoundException;
import com.elmakaoui.notificationservice.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
@Slf4j
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Optional<Notification> handle(CreditEvent event) {
        NotificationType type = toNotificationType(event.type());
        if (type == null) {
            log.debug("Ignored {} {} (not a decision)", event.type(), event.reference());
            return Optional.empty();
        }
        if (notificationRepository.existsByEventId(event.eventId())) {
            log.info("Duplicate event {} ignored ({} {})", event.eventId(), event.type(), event.reference());
            return Optional.empty();
        }
        Notification notification = Notification.builder()
                .eventId(event.eventId())
                .customerId(event.customerId())
                .reference(event.reference())
                .type(type)
                .title(type == NotificationType.CREDIT_ACCEPTED ? "Credit request accepted" : "Credit request rejected")
                .message(message(event, type))
                .read(false)
                .createdAt(Instant.now())
                .build();
        return Optional.of(notificationRepository.saveAndFlush(notification));
    }

    @Transactional(readOnly = true)
    public List<Notification> getByCustomer(Long customerId) {
        return notificationRepository.findByCustomerIdOrderByCreatedAtDescIdDesc(customerId);
    }

    @Transactional(readOnly = true)
    public long countUnread(Long customerId) {
        return notificationRepository.countByCustomerIdAndReadFalse(customerId);
    }

    public Notification markAsRead(Long id, Long customerId) {
        Notification notification = notificationRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new NotificationNotFoundException(id));
        notification.setRead(true);
        return notification;
    }

    public int markAllAsRead(Long customerId) {
        return notificationRepository.markAllAsRead(customerId);
    }

    private NotificationType toNotificationType(String eventType) {
        return switch (eventType) {
            case "CREDIT_ACCEPTED" -> NotificationType.CREDIT_ACCEPTED;
            case "CREDIT_REJECTED" -> NotificationType.CREDIT_REJECTED;
            case null, default -> null;
        };
    }

    private String message(CreditEvent event, NotificationType type) {
        String amount = NumberFormat.getNumberInstance(Locale.US).format(event.amount());
        String decision = type == NotificationType.CREDIT_ACCEPTED ? "accepted" : "rejected";
        String text = "Your credit request %s of %s MAD over %d months has been %s."
                .formatted(event.reference(), amount, event.durationMonths(), decision);
        if (event.decisionReason() != null && !event.decisionReason().isBlank()) {
            text += " Reason: " + event.decisionReason();
        }
        return text;
    }
}
