package com.elmakaoui.creditservice.exceptions;

public class CreditRequestNotFoundException extends RuntimeException {
    public CreditRequestNotFoundException(String reference) {
        super("Credit request not found: " + reference);
    }
}
