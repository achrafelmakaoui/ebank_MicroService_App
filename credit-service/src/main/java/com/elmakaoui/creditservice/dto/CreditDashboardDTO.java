package com.elmakaoui.creditservice.dto;

import java.time.LocalDate;

public record CreditDashboardDTO(
        LocalDate from,
        LocalDate to,
        long pending,
        long accepted,
        long rejected,
        long total,
        Double averageDecisionSeconds
) {
}
