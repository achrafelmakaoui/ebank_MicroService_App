package com.elmakaoui.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmDiscordLinkDTO(
        @NotBlank @Size(max = 20)
        String code,

        @NotBlank @Size(max = 32)
        String discordUserId,

        @NotBlank @Size(max = 100)
        String discordUsername
) {
}
