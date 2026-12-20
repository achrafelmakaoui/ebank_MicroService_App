package com.elmakaoui.creditservice;

import com.elmakaoui.creditservice.events.CreditEventPublisher;
import com.elmakaoui.creditservice.repository.DiscordLinkCodeRepository;
import com.elmakaoui.creditservice.repository.DiscordLinkRepository;
import com.elmakaoui.creditservice.security.KeycloakRolesConverter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:discord-link-test"})
@AutoConfigureMockMvc
class DiscordLinkTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private DiscordLinkRepository links;
    @Autowired
    private DiscordLinkCodeRepository codes;
    @MockitoBean
    private CreditEventPublisher publisher;

    @BeforeEach
    void clean() {
        links.deleteAll();
        codes.deleteAll();
    }

    @Test
    void codeLinksTheDiscordAccountOnce() throws Exception {
        String code = newCode(1);
        confirm(code.toLowerCase(), "111").andExpect(status().isNoContent());
        mvc.perform(get("/discord-links/me").with(user("CLIENT", 1L)))
                .andExpect(jsonPath("$.linked").value(true))
                .andExpect(jsonPath("$.discordUsername").value("user111"));
        mvc.perform(get("/discord-links/me").with(user("CLIENT", 2L)))
                .andExpect(jsonPath("$.linked").value(false));
        confirm(code, "222").andExpect(status().isNotFound());
    }

    @Test
    void wrongExpiredAndReplacedCodesAreRefused() throws Exception {
        confirm("NOTACODE", "111").andExpect(status().isNotFound());

        String replaced = newCode(1);
        String current = newCode(1);
        confirm(replaced, "111").andExpect(status().isNotFound());

        var stored = codes.findByCode(current).orElseThrow();
        stored.setExpiresAt(Instant.now().minusSeconds(1));
        codes.save(stored);
        confirm(current, "111").andExpect(status().isNotFound());
    }

    @Test
    void aDiscordAccountCannotBelongToTwoCustomers() throws Exception {
        confirm(newCode(1), "111").andExpect(status().isNoContent());
        confirm(newCode(2), "111").andExpect(status().isConflict());
    }

    @Test
    void unlinkAllowsANewLink() throws Exception {
        confirm(newCode(1), "111").andExpect(status().isNoContent());
        mvc.perform(post("/discord-links/me/code").with(user("CLIENT", 1L))).andExpect(status().isConflict());
        mvc.perform(delete("/discord-links/me").with(user("CLIENT", 1L))).andExpect(status().isNoContent());
        confirm(newCode(1), "222").andExpect(status().isNoContent());
    }

    @Test
    void onlyTheBotConfirmsAndOnlyClientsGetCodes() throws Exception {
        String body = "{\"code\":\"" + newCode(1) + "\",\"discordUserId\":\"111\",\"discordUsername\":\"x\"}";
        for (String role : List.of("CLIENT", "CONSEILLER")) {
            mvc.perform(post("/discord-links").with(user(role, 1L))
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        }
        mvc.perform(post("/discord-links").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/discord-links/me/code").with(user("CHATBOT", null))).andExpect(status().isForbidden());
        mvc.perform(get("/credit-requests").with(user("CHATBOT", null))).andExpect(status().isForbidden());
    }

    private String newCode(long customerId) throws Exception {
        return JsonPath.read(mvc.perform(post("/discord-links/me/code").with(user("CLIENT", customerId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.code");
    }

    private ResultActions confirm(String code, String discordUserId) throws Exception {
        return mvc.perform(post("/discord-links").with(user("CHATBOT", null))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"%s\",\"discordUserId\":\"%s\",\"discordUsername\":\"user%s\"}"
                        .formatted(code, discordUserId, discordUserId)));
    }

    private RequestPostProcessor user(String role, Long customerId) {
        return jwt().jwt(token -> {
            token.claim("realm_access", Map.of("roles", List.of(role)));
            if (customerId != null) {
                token.claim("customerId", customerId);
            }
        }).authorities(new KeycloakRolesConverter());
    }
}
