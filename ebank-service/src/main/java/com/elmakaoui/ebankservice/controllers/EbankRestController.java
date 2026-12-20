package com.elmakaoui.ebankservice.controllers;

import com.elmakaoui.ebankservice.entities.BankAccount;
import com.elmakaoui.ebankservice.services.EbankService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class EbankRestController {
    private EbankService ebankService;

    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    @GetMapping("/accounts")
    public List<BankAccount> getBankAccounts(Authentication authentication, @AuthenticationPrincipal Jwt jwt){
        return isAdvisor(authentication)
                ? ebankService.getAllBankAccounts()
                : ebankService.getBankAccountsByCustomer(customerId(jwt));
    }

    @GetMapping("/accounts/{id}")
    public BankAccount getBankAccountById(@PathVariable String id, Authentication authentication,
                                          @AuthenticationPrincipal Jwt jwt){
        BankAccount bankAccount = ebankService.getBankAccountById(id);
        // 404 and not 403, so a client cannot find out which accounts exist
        if (!isAdvisor(authentication) && bankAccount.getCustomerId() != customerId(jwt)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bank Account Not Found");
        }
        return bankAccount;
    }

    @PostMapping("/accounts")
    public BankAccount save(@RequestBody BankAccount bankAccount){
        return ebankService.save(bankAccount);
    }

    private static boolean isAdvisor(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CONSEILLER".equals(authority.getAuthority()));
    }

    private static long customerId(Jwt jwt) {
        if (jwt.getClaim("customerId") instanceof Number customerId) {
            return customerId.longValue();
        }
        throw new AccessDeniedException("This user is not linked to a bank customer");
    }
}
