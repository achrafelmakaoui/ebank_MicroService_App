package com.elmakaoui.creditservice.exceptions;

import com.elmakaoui.creditservice.enums.CreditStatus;

public class CreditRequestAlreadyDecidedException extends RuntimeException {
    public CreditRequestAlreadyDecidedException(String reference, CreditStatus status) {
        super("Credit request " + reference + " is already " + status);
    }
}
