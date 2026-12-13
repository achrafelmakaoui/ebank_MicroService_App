package com.elmakaoui.creditservice;

import com.elmakaoui.creditservice.events.CreditEventPublisher;
import com.elmakaoui.creditservice.security.KeycloakRolesConverter;
import com.jayway.jsonpath.JsonPath;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:credit-security-test"})
@AutoConfigureMockMvc
class CreditSecurityTests {
    private static final String REQUEST = "{\"customerId\":99,\"amount\":50000,\"durationMonths\":24}";
    private static final String DECISION = "{\"status\":\"ACCEPTED\",\"reason\":\"ok\"}";

    @Autowired
    private MockMvc mvc;

    // no event is sent to the real Kafka
    @MockitoBean
    private CreditEventPublisher publisher;

    @Test
    void everythingNeedsAToken() throws Exception {
        mvc.perform(get("/credit-requests")).andExpect(status().isUnauthorized());
        mvc.perform(get("/credit-requests/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/credit-requests/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(post("/credit-requests").contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clientCannotUseAdvisorApi() throws Exception {
        String reference = submit(1);
        mvc.perform(get("/credit-requests").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(get("/credit-requests/dashboard").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(put("/credit-requests/" + reference + "/decision").with(client(1))
                .contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isForbidden());
    }

    @Test
    void advisorDecidesButCannotSubmit() throws Exception {
        String reference = submit(1);
        mvc.perform(get("/credit-requests").with(advisor())).andExpect(status().isOk());
        mvc.perform(get("/credit-requests/dashboard").with(advisor())).andExpect(status().isOk());
        mvc.perform(get("/credit-requests/" + reference).with(advisor())).andExpect(status().isOk());
        mvc.perform(put("/credit-requests/" + reference + "/decision").with(advisor())
                .contentType(MediaType.APPLICATION_JSON).content(DECISION)).andExpect(status().isOk());
        mvc.perform(post("/credit-requests").with(advisor())
                .contentType(MediaType.APPLICATION_JSON).content(REQUEST)).andExpect(status().isForbidden());
    }

    @Test
    void clientOnlySeesOwnRequests() throws Exception {
        String reference = submit(7);
        mvc.perform(get("/credit-requests/me").with(client(7))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reference").value(reference));
        mvc.perform(get("/credit-requests/me").with(client(8))).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/credit-requests/" + reference).with(client(7))).andExpect(status().isOk());
        mvc.perform(get("/credit-requests/" + reference).with(client(8))).andExpect(status().isNotFound());
    }

    @Test
    void clientWithoutCustomerIdIsRefused() throws Exception {
        mvc.perform(get("/credit-requests/me").with(user("CLIENT", null))).andExpect(status().isForbidden());
    }

    // the customerId sent in the body (99) must be ignored
    private String submit(long customerId) throws Exception {
        String body = mvc.perform(post("/credit-requests").with(client(customerId))
                        .contentType(MediaType.APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(customerId))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.reference");
    }

    private RequestPostProcessor client(long customerId) {
        return user("CLIENT", customerId);
    }

    private RequestPostProcessor advisor() {
        return user("CONSEILLER", null);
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
