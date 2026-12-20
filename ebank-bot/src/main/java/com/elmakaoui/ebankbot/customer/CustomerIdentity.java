package com.elmakaoui.ebankbot.customer;

// The verified customer the bot is talking to, or the reason why there is none.
public record CustomerIdentity(Long customerId, String refusal) {

    public static CustomerIdentity of(Long customerId) {
        return new CustomerIdentity(customerId, null);
    }

    public static CustomerIdentity refused(String reason) {
        return new CustomerIdentity(null, reason);
    }
}
