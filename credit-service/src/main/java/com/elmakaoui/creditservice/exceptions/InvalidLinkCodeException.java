package com.elmakaoui.creditservice.exceptions;

public class InvalidLinkCodeException extends RuntimeException {
    public InvalidLinkCodeException() {
        super("This code is invalid or has expired");
    }
}
