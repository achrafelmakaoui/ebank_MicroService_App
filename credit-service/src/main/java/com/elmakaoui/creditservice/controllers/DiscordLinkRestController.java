package com.elmakaoui.creditservice.controllers;

import com.elmakaoui.creditservice.dto.ConfirmDiscordLinkDTO;
import com.elmakaoui.creditservice.dto.DiscordLinkCodeDTO;
import com.elmakaoui.creditservice.dto.DiscordLinkStatusDTO;
import com.elmakaoui.creditservice.security.CurrentCustomer;
import com.elmakaoui.creditservice.services.DiscordLinkService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/discord-links")
public class DiscordLinkRestController {
    private final DiscordLinkService discordLinkService;

    public DiscordLinkRestController(DiscordLinkService discordLinkService) {
        this.discordLinkService = discordLinkService;
    }

    @GetMapping("/me")
    public DiscordLinkStatusDTO status(@AuthenticationPrincipal Jwt jwt) {
        return discordLinkService.status(CurrentCustomer.id(jwt));
    }

    @PostMapping("/me/code")
    @ResponseStatus(HttpStatus.CREATED)
    public DiscordLinkCodeDTO createCode(@AuthenticationPrincipal Jwt jwt) {
        return discordLinkService.createCode(CurrentCustomer.id(jwt));
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        discordLinkService.unlink(CurrentCustomer.id(jwt));
    }

    // called by the chatbot only, when a Discord user sends "!link CODE"
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@Valid @RequestBody ConfirmDiscordLinkDTO dto) {
        discordLinkService.confirm(dto);
    }
}
