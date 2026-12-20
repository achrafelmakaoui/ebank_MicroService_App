package com.elmakaoui.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// the customer is the key & a new code replaces the previous one
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class DiscordLinkCode {
    @Id
    private Long customerId;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private Instant expiresAt;
}
