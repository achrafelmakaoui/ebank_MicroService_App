package com.elmakaoui.customerservice.controllers;

import com.elmakaoui.customerservice.entities.Customer;
import com.elmakaoui.customerservice.service.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class CustomerRestController {

    private CustomerService customerService;


    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/customers")
    public List<Customer> getAllCustomers(){
        return customerService.getAllCustomers();
    }
    @GetMapping("/customers/{id}")
    public Customer findCustomerById(@PathVariable Long id, Authentication authentication,
                                     @AuthenticationPrincipal Jwt jwt){
        boolean client = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CLIENT".equals(authority.getAuthority()));
        // 404 and not 403, so a client cannot find out which customers exist
        if (client && !(jwt.getClaim("customerId") instanceof Number own && own.longValue() == id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer Not Found");
        }
        return customerService.findCustomerById(id);
    }

    @PostMapping("/customers")
    public Customer saveCustomer(@RequestBody Customer customer){
        return customerService.saveCustomer(customer);
    }
}

