package com.elmakaoui.creditservice.services;

import com.elmakaoui.creditservice.dto.CreditDashboardDTO;
import com.elmakaoui.creditservice.dto.CreditDecisionDTO;
import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;
import com.elmakaoui.creditservice.exceptions.CreditRequestAlreadyDecidedException;
import com.elmakaoui.creditservice.exceptions.CreditRequestNotFoundException;
import com.elmakaoui.creditservice.exceptions.InvalidDecisionException;
import com.elmakaoui.creditservice.exceptions.InvalidPeriodException;
import com.elmakaoui.creditservice.repository.CreditRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.OptionalDouble;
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

    @Transactional(readOnly = true)
    public List<CreditRequest> getAll() {
        return creditRequestRepository.findAllByOrderBySubmittedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> getByCustomer(Long customerId) {
        return creditRequestRepository.findByCustomerIdOrderBySubmittedAtDesc(customerId);
    }

    @Transactional(readOnly = true)
    public CreditRequest getByReference(String reference) {
        return creditRequestRepository.findByReference(reference)
                .orElseThrow(() -> new CreditRequestNotFoundException(reference));
    }

    public CreditRequest decide(String reference, CreditDecisionDTO dto) {
        if (dto.status() == CreditStatus.PENDING) {
            throw new InvalidDecisionException("Decision must be ACCEPTED or REJECTED");
        }
        CreditRequest creditRequest = getByReference(reference);
        if (creditRequest.getStatus() != CreditStatus.PENDING) {
            throw new CreditRequestAlreadyDecidedException(reference, creditRequest.getStatus());
        }
        creditRequest.setStatus(dto.status());
        creditRequest.setDecisionReason(dto.reason().trim());
        creditRequest.setDecidedAt(Instant.now());
        return creditRequestRepository.saveAndFlush(creditRequest);
    }

    @Transactional(readOnly = true)
    public CreditDashboardDTO dashboard(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidPeriodException("'from' must be before or equal to 'to'");
        }
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from != null ? from.atStartOfDay(zone).toInstant() : Instant.EPOCH;
        Instant end = to != null ? to.plusDays(1).atStartOfDay(zone).toInstant() : Instant.now().plusSeconds(1);

        long pending = creditRequestRepository.countByStatusAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(CreditStatus.PENDING, start, end);
        long accepted = creditRequestRepository.countByStatusAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(CreditStatus.ACCEPTED, start, end);
        long rejected = creditRequestRepository.countByStatusAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(CreditStatus.REJECTED, start, end);

        OptionalDouble average = creditRequestRepository.findDecisionTimes(start, end).stream()
                .mapToLong(times -> Duration.between((Instant) times[0], (Instant) times[1]).toMillis())
                .average();

        return new CreditDashboardDTO(from, to, pending, accepted, rejected,
                pending + accepted + rejected, average.isPresent() ? average.getAsDouble() / 1000 : null);
    }

    private String newReference() {
        String reference;
        do {
            reference = "CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (creditRequestRepository.existsByReference(reference));
        return reference;
    }
}
