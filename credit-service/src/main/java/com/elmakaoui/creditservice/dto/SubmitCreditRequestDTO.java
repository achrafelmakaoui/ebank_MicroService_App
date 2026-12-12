package com.elmakaoui.creditservice.dto;

import jakarta.validation.constraints.*;

public record SubmitCreditRequestDTO(
        @NotNull @Positive
        Long customerId,

        @NotNull @DecimalMin("1000") @DecimalMax("1000000")
        Double amount,

        @NotNull @Min(6) @Max(360)
        Integer durationMonths
) {
}
