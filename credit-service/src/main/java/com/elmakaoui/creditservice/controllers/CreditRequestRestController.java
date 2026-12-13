package com.elmakaoui.creditservice.controllers;

import com.elmakaoui.creditservice.dto.CreditDashboardDTO;
import com.elmakaoui.creditservice.dto.CreditDecisionDTO;
import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.exceptions.CreditRequestNotFoundException;
import com.elmakaoui.creditservice.services.CreditRequestService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
    public CreditRequest submit(@Valid @RequestBody SubmitCreditRequestDTO dto, @AuthenticationPrincipal Jwt jwt) {
        return creditRequestService.submit(customerId(jwt), dto, CreditChannel.ANGULAR);
    }

    @GetMapping("/credit-requests")
    public List<CreditRequest> getAll() {
        return creditRequestService.getAll();
    }

    @GetMapping("/credit-requests/me")
    public List<CreditRequest> getMine(@AuthenticationPrincipal Jwt jwt) {
        return creditRequestService.getByCustomer(customerId(jwt));
    }

    @GetMapping("/credit-requests/dashboard")
    public CreditDashboardDTO dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditRequestService.dashboard(from, to);
    }

    @GetMapping("/credit-requests/{reference}")
    public CreditRequest getByReference(@PathVariable String reference, Authentication authentication,
                                        @AuthenticationPrincipal Jwt jwt) {
        CreditRequest request = creditRequestService.getByReference(reference);
        boolean advisor = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CONSEILLER".equals(authority.getAuthority()));
        // 404 and not 403, so a customer cannot find out that the reference exists
        if (!advisor && !request.getCustomerId().equals(customerId(jwt))) {
            throw new CreditRequestNotFoundException(reference);
        }
        return request;
    }

    @PutMapping("/credit-requests/{reference}/decision")
    public CreditRequest decide(@PathVariable String reference, @Valid @RequestBody CreditDecisionDTO dto) {
        return creditRequestService.decide(reference, dto);
    }

    private Long customerId(Jwt jwt) {
        if (jwt.getClaim("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new AccessDeniedException("This user is not linked to a bank customer");
    }
}
