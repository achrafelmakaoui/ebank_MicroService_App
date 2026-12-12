package com.elmakaoui.creditservice.controllers;

import com.elmakaoui.creditservice.dto.CreditDashboardDTO;
import com.elmakaoui.creditservice.dto.CreditDecisionDTO;
import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.services.CreditRequestService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
public class CreditRequestRestController {
    private final CreditRequestService creditRequestService;

    public CreditRequestRestController(CreditRequestService creditRequestService) {
        this.creditRequestService = creditRequestService;
    }

    @PostMapping("/credit-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public CreditRequest submit(@Valid @RequestBody SubmitCreditRequestDTO dto) {
        return creditRequestService.submit(dto, CreditChannel.ANGULAR);
    }

    @GetMapping("/credit-requests")
    public List<CreditRequest> getAll() {
        return creditRequestService.getAll();
    }

    // TODO Phase 4: take the customer from the Keycloak token instead of the URL
    @GetMapping("/credit-requests/customer/{customerId}")
    public List<CreditRequest> getByCustomer(@PathVariable Long customerId) {
        return creditRequestService.getByCustomer(customerId);
    }

    // e.g. /credit-requests/dashboard?from=2026-12-01&to=2026-12-31 (both optional)
    @GetMapping("/credit-requests/dashboard")
    public CreditDashboardDTO dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditRequestService.dashboard(from, to);
    }

    @GetMapping("/credit-requests/{reference}")
    public CreditRequest getByReference(@PathVariable String reference) {
        return creditRequestService.getByReference(reference);
    }

    @PutMapping("/credit-requests/{reference}/decision")
    public CreditRequest decide(@PathVariable String reference, @Valid @RequestBody CreditDecisionDTO dto) {
        return creditRequestService.decide(reference, dto);
    }
}
