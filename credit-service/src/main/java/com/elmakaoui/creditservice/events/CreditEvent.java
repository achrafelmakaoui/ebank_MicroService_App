package com.elmakaoui.creditservice.events;

import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;

import java.time.Instant;
import java.util.UUID;

public record CreditEvent(
        String eventId,
        CreditEventType type,
        Instant occurredAt,
        String reference,
        Long customerId,
        double amount,
        int durationMonths,
        CreditStatus status,
        CreditChannel channel,
        String decisionReason
) {
    public static CreditEvent of(CreditEventType type, CreditRequest request) {
        return new CreditEvent(
                UUID.randomUUID().toString(),
                type,
                Instant.now(),
                request.getReference(),
                request.getCustomerId(),
                request.getAmount(),
                request.getDurationMonths(),
                request.getStatus(),
                request.getChannel(),
                request.getDecisionReason()
        );
    }
}
