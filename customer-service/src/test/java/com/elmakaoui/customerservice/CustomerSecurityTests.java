package com.elmakaoui.customerservice;

import com.elmakaoui.customerservice.security.KeycloakRolesConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:customer-security-test"})
@AutoConfigureMockMvc
class CustomerSecurityTests {
    private static final String NEW_CUSTOMER = "{\"name\":\"Test\",\"email\":\"test@ebank.example\"}";

    @Autowired
    private MockMvc mvc;

    @Test
    void everythingNeedsAToken() throws Exception {
        mvc.perform(get("/customers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/customers/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientOnlyReadsTheirOwnProfile() throws Exception {
        mvc.perform(get("/customers/1").with(user("CLIENT", 1))).andExpect(status().isOk());
        mvc.perform(get("/customers/2").with(user("CLIENT", 1))).andExpect(status().isNotFound());
        mvc.perform(get("/customers").with(user("CLIENT", 1))).andExpect(status().isForbidden());
        mvc.perform(post("/customers").with(user("CLIENT", 1)).contentType(MediaType.APPLICATION_JSON)
                .content(NEW_CUSTOMER)).andExpect(status().isForbidden());
    }

    @Test
    void advisorReadsAndCreatesCustomers() throws Exception {
        mvc.perform(get("/customers").with(user("CONSEILLER", null))).andExpect(status().isOk());
        mvc.perform(get("/customers/2").with(user("CONSEILLER", null))).andExpect(jsonPath("$.name").value("Ayoub"));
        mvc.perform(get("/customers/999").with(user("CONSEILLER", null))).andExpect(status().isNotFound());
        mvc.perform(post("/customers").with(user("CONSEILLER", null)).contentType(MediaType.APPLICATION_JSON)
                .content(NEW_CUSTOMER)).andExpect(status().isOk());
    }

    @Test
    void serviceAccountsOnlyGetWhatTheyNeed() throws Exception {
        mvc.perform(get("/customers/2").with(user("SERVICE", null))).andExpect(status().isOk());
        mvc.perform(get("/customers").with(user("SERVICE", null))).andExpect(status().isForbidden());
        mvc.perform(get("/customers/2").with(user("CHATBOT", null))).andExpect(status().isForbidden());
        for (String role : List.of("CLIENT", "CONSEILLER", "SERVICE")) {
            mvc.perform(post("/mcp").with(user(role, null))).andExpect(status().isForbidden());
        }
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
