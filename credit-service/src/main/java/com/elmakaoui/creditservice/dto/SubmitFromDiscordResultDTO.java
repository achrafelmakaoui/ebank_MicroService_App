package com.elmakaoui.creditservice.dto;

public record SubmitFromDiscordResultDTO(Outcome outcome, String reference, String message) {
    public enum Outcome { VALID, SUBMITTED, NOT_LINKED, INVALID }
}
