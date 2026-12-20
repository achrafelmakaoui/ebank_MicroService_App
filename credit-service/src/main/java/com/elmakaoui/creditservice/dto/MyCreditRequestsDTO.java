package com.elmakaoui.creditservice.dto;

import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record MyCreditRequestsDTO(boolean linked, int total, List<Item> latest) {

    public record Item(String reference, Double amountMad, Integer durationMonths, CreditStatus status,
                       String decisionReason, String submittedAt, String decidedAt, CreditChannel channel) {
        private static final DateTimeFormatter DATE =
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

        public static Item of(CreditRequest request) {
            return new Item(request.getReference(), request.getAmount(), request.getDurationMonths(),
                    request.getStatus(), request.getDecisionReason(),
                    format(request.getSubmittedAt()), format(request.getDecidedAt()), request.getChannel());
        }

        private static String format(Instant instant) {
            return instant == null ? null : DATE.format(instant);
        }
    }
}
