package com.elmakaoui.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// one Discord account <-> one bank customer
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DiscordLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private Long customerId;

    @Column(nullable = false, unique = true, updatable = false)
    private String discordUserId;

    @Column(nullable = false)
    private String discordUsername;

    @Column(nullable = false, updatable = false)
    private Instant linkedAt;
}
