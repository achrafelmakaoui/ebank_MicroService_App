package com.elmakaoui.creditservice.services;

import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;
import com.elmakaoui.creditservice.repository.CreditRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class CreditRequestService {
    private final CreditRequestRepository creditRequestRepository;

    public CreditRequestService(CreditRequestRepository creditRequestRepository) {
        this.creditRequestRepository = creditRequestRepository;
    }

    public CreditRequest submit(SubmitCreditRequestDTO dto, CreditChannel channel) {
        CreditRequest creditRequest = CreditRequest.builder()
                .reference(newReference())
                .customerId(dto.customerId())
                .amount(dto.amount())
                .durationMonths(dto.durationMonths())
                .status(CreditStatus.PENDING)
                .channel(channel)
                .submittedAt(Instant.now())
                .build();
        return creditRequestRepository.save(creditRequest);
    }

    private String newReference() {
        String reference;
        do {
            reference = "CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (creditRequestRepository.existsByReference(reference));
        return reference;
    }
}
