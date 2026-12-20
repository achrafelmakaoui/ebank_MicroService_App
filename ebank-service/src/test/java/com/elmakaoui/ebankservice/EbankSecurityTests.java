package com.elmakaoui.ebankservice;

import com.elmakaoui.ebankservice.feign.CustomerRestClient;
import com.elmakaoui.ebankservice.repository.BankAccountRepository;
import com.elmakaoui.ebankservice.security.KeycloakRolesConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:ebank-security-test"})
@AutoConfigureMockMvc
class EbankSecurityTests {
    private static final String NEW_ACCOUNT = "{\"type\":\"SAVING-ACCOUNT\",\"balance\":100,\"customerId\":1}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BankAccountRepository accounts;
    @MockitoBean
    private CustomerRestClient customerRestClient;

    @Test
    void everythingNeedsAToken() throws Exception {
        mvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/accounts/" + accountOf(1))).andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientOnlySeesTheirOwnAccounts() throws Exception {
        mvc.perform(get("/accounts").with(user("CLIENT", 1)))
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[*].customerId", everyItem(is(1))));
        mvc.perform(get("/accounts/" + accountOf(1)).with(user("CLIENT", 1))).andExpect(status().isOk());
        mvc.perform(get("/accounts/" + accountOf(2)).with(user("CLIENT", 1))).andExpect(status().isNotFound());
        mvc.perform(get("/accounts").with(user("CLIENT", null))).andExpect(status().isForbidden());
        mvc.perform(post("/accounts").with(user("CLIENT", 1)).contentType(MediaType.APPLICATION_JSON)
                .content(NEW_ACCOUNT)).andExpect(status().isForbidden());
    }

    @Test
    void advisorSeesEveryAccount() throws Exception {
        mvc.perform(get("/accounts").with(user("CONSEILLER", null)))
                .andExpect(jsonPath("$.length()").value((int) accounts.count()));
        mvc.perform(get("/accounts/" + accountOf(2)).with(user("CONSEILLER", null))).andExpect(status().isOk());
        mvc.perform(get("/accounts/unknown").with(user("CONSEILLER", null))).andExpect(status().isNotFound());
    }

    @Test
    void onlyTheBotReachesTheMcpServer() throws Exception {
        for (String role : List.of("CLIENT", "CONSEILLER", "SERVICE")) {
            mvc.perform(post("/mcp").with(user(role, null))).andExpect(status().isForbidden());
        }
        mvc.perform(get("/accounts").with(user("CHATBOT", null))).andExpect(status().isForbidden());
    }

    private String accountOf(long customerId) {
        return accounts.findByCustomerId(customerId).getFirst().getId();
    }

    private RequestPostProcessor user(String role, Integer customerId) {
        return jwt().jwt(token -> {
            token.claim("realm_access", Map.of("roles", List.of(role)));
            if (customerId != null) {
                token.claim("customerId", customerId.longValue());
            }
        }).authorities(new KeycloakRolesConverter());
    }
}
