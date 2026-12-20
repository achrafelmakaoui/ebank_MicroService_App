package com.elmakaoui.creditservice.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentCustomer {

    private CurrentCustomer() {
    }

    // the bank customer of the logged-in user, set by Keycloak in the "customerId" claim
    public static Long id(Jwt jwt) {
        if (jwt.getClaim("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new AccessDeniedException("This user is not linked to a bank customer");
    }
}
