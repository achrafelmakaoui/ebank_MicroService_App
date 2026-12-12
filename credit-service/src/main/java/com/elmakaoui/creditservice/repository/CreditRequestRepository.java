package com.elmakaoui.creditservice.repository;

import com.elmakaoui.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    boolean existsByReference(String reference);

    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findAllByOrderBySubmittedAtDesc();

    List<CreditRequest> findByCustomerIdOrderBySubmittedAtDesc(Long customerId);
}
