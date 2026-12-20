package com.elmakaoui.creditservice.dto;

import java.time.Instant;

public record DiscordLinkCodeDTO(String code, Instant expiresAt) {
}
