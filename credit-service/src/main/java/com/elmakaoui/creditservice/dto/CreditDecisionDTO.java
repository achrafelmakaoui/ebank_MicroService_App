package com.elmakaoui.creditservice.dto;

import com.elmakaoui.creditservice.enums.CreditStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreditDecisionDTO(
        @NotNull
        CreditStatus status,

        @NotBlank @Size(max = 500)
        String reason
) {
}
