package com.elmakaoui.creditservice.repository;

import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    boolean existsByReference(String reference);

    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findAllByOrderBySubmittedAtDesc();

    List<CreditRequest> findByCustomerIdOrderBySubmittedAtDesc(Long customerId);

    long countByStatusAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(CreditStatus status, Instant from, Instant to);

    @Query("select r.submittedAt, r.decidedAt from CreditRequest r " +
            "where r.decidedAt is not null and r.submittedAt >= :from and r.submittedAt < :to")
    List<Object[]> findDecisionTimes(@Param("from") Instant from, @Param("to") Instant to);
}
