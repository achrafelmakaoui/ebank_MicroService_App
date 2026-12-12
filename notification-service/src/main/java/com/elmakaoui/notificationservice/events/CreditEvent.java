package com.elmakaoui.notificationservice.events;

import java.time.Instant;

public record CreditEvent(
        String eventId,
        String type,
        Instant occurredAt,
        String reference,
        Long customerId,
        double amount,
        int durationMonths,
        String status,
        String channel,
        String decisionReason
) {
}
