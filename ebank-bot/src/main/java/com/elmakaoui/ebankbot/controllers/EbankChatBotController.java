package com.elmakaoui.ebankbot.controllers;

import com.elmakaoui.ebankbot.agents.EbankAIAgent;
import com.elmakaoui.ebankbot.customer.MyBankToolsFactory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatBotController {
    private final EbankAIAgent ebankAIAgent;
    private final MyBankToolsFactory myBankTools;

    public EbankChatBotController(EbankAIAgent ebankAIAgent, MyBankToolsFactory myBankTools) {
        this.ebankAIAgent = ebankAIAgent;
        this.myBankTools = myBankTools;
    }

    @GetMapping(value = "/chat", produces = MediaType.TEXT_PLAIN_VALUE)
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId,
            Authentication authentication, @AuthenticationPrincipal Jwt jwt) {
        return ebankAIAgent.chat(new Prompt(query), memoryId(jwt, conversationId), audience(authentication, jwt));
    }

    @GetMapping(value = "/chatStream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chatStream(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId,
            Authentication authentication, @AuthenticationPrincipal Jwt jwt) {
        return ebankAIAgent.chatStream(new Prompt(query), memoryId(jwt, conversationId), audience(authentication, jwt));
    }

    // the user is part of the id, so nobody can continue the conversation of someone else
    private static String memoryId(Jwt jwt, String conversationId) {
        return "web:" + jwt.getSubject() + ":" + conversationId;
    }

    private EbankAIAgent.Audience audience(Authentication authentication, Jwt jwt) {
        boolean advisor = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CONSEILLER".equals(authority.getAuthority()));
        if (advisor) {
            return ebankAIAgent.advisor();
        }
        if (jwt.getClaim("customerId") instanceof Number customerId) {
            return ebankAIAgent.customer(myBankTools.forCustomer(customerId.longValue()));
        }
        throw new AccessDeniedException("This user is not linked to a bank customer");
    }
}
