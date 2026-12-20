package com.elmakaoui.creditservice.exceptions;

public class DiscordAlreadyLinkedException extends RuntimeException {
    public DiscordAlreadyLinkedException(String message) {
        super(message);
    }
}
