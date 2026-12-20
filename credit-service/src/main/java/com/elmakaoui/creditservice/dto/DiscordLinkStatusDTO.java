package com.elmakaoui.creditservice.dto;

import java.time.Instant;

public record DiscordLinkStatusDTO(boolean linked, String discordUsername, Instant linkedAt) {
}
