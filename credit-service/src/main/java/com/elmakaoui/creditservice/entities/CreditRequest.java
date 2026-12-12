package com.elmakaoui.creditservice.entities;

import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private String reference;

    @Column(nullable = false, updatable = false)
    private Long customerId;

    @Column(nullable = false, updatable = false)
    private double amount;

    @Column(nullable = false, updatable = false)
    private int durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private CreditChannel channel;

    @Column(nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(length = 500)
    private String decisionReason;

    private Instant decidedAt;

    @Version
    @JsonIgnore
    private Long version;
}
