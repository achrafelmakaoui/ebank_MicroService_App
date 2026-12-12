package com.elmakaoui.creditservice.repository;

import com.elmakaoui.creditservice.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    boolean existsByReference(String reference);
}
