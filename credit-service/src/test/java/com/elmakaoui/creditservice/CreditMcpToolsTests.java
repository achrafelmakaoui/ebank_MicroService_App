package com.elmakaoui.creditservice;

import com.elmakaoui.creditservice.dto.CreditDecisionDTO;
import com.elmakaoui.creditservice.dto.MyCreditRequestsDTO;
import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.dto.SubmitFromDiscordResultDTO;
import com.elmakaoui.creditservice.dto.SubmitFromDiscordResultDTO.Outcome;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.entities.DiscordLink;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.enums.CreditStatus;
import com.elmakaoui.creditservice.events.CreditEventPublisher;
import com.elmakaoui.creditservice.mcp.CreditMcpTools;
import com.elmakaoui.creditservice.repository.CreditRequestRepository;
import com.elmakaoui.creditservice.repository.DiscordLinkRepository;
import com.elmakaoui.creditservice.security.KeycloakRolesConverter;
import com.elmakaoui.creditservice.services.CreditRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.datasource.url=jdbc:h2:mem:credit-mcp-test"})
@AutoConfigureMockMvc
class CreditMcpToolsTests {
    @Autowired
    private CreditMcpTools tools;
    @Autowired
    private CreditRequestService service;
    @Autowired
    private CreditRequestRepository requests;
    @Autowired
    private DiscordLinkRepository links;
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CreditEventPublisher publisher;

    @BeforeEach
    void linkCustomerOne() {
        requests.deleteAll();
        links.deleteAll();
        links.save(DiscordLink.builder().customerId(1L).discordUserId("111")
                .discordUsername("achraf").linkedAt(Instant.now()).build());
    }

    @Test
    void savesTheRequestForTheLinkedCustomer() {
        SubmitFromDiscordResultDTO result = tools.submitCreditRequest("111", 50000.0, 24);

        assertThat(result.outcome()).isEqualTo(Outcome.SUBMITTED);
        CreditRequest saved = requests.findByReference(result.reference()).orElseThrow();
        assertThat(saved.getCustomerId()).isEqualTo(1L);
        assertThat(saved.getChannel()).isEqualTo(CreditChannel.DISCORD);
        assertThat(saved.getStatus()).isEqualTo(CreditStatus.PENDING);
    }

    @Test
    void savesNothingForAnUnlinkedAccountOrInvalidValues() {
        assertThat(tools.submitCreditRequest("999", 50000.0, 24).outcome()).isEqualTo(Outcome.NOT_LINKED);
        assertThat(tools.submitCreditRequest("111", 10.0, 24).message()).contains("amount");
        assertThat(tools.submitCreditRequest("111", 50000.0, 1000).message()).contains("durationMonths");
        assertThat(tools.submitCreditRequest("111", null, null).outcome()).isEqualTo(Outcome.INVALID);
        assertThat(requests.count()).isZero();
    }

    @Test
    void checkAppliesTheSameRulesAndSavesNothing() {
        assertThat(tools.checkCreditRequest("111", 50000.0, 24).outcome()).isEqualTo(Outcome.VALID);
        assertThat(tools.checkCreditRequest("999", 50000.0, 24).outcome()).isEqualTo(Outcome.NOT_LINKED);
        assertThat(tools.checkCreditRequest("111", 10.0, 24).outcome()).isEqualTo(Outcome.INVALID);
        assertThat(requests.count()).isZero();
    }

    @Test
    void listsOnlyTheRequestsOfTheLinkedCustomer() {
        String older = tools.submitCreditRequest("111", 50000.0, 24).reference();
        service.submit(1L, new SubmitCreditRequestDTO(60000.0, 12), CreditChannel.ANGULAR);
        service.submit(2L, new SubmitCreditRequestDTO(70000.0, 12), CreditChannel.ANGULAR);
        service.decide(older, new CreditDecisionDTO(CreditStatus.REJECTED, "Revenus insuffisants"));

        MyCreditRequestsDTO mine = tools.listMyCreditRequests("111");

        assertThat(mine.total()).isEqualTo(2);
        assertThat(mine.latest()).extracting(MyCreditRequestsDTO.Item::amountMad).containsExactly(60000.0, 50000.0);
        assertThat(mine.latest().get(1).status()).isEqualTo(CreditStatus.REJECTED);
        assertThat(mine.latest().get(1).decisionReason()).isEqualTo("Revenus insuffisants");
    }

    @Test
    void findsTheCustomerBehindADiscordAccount() {
        assertThat(tools.findLinkedCustomer("111").customerId()).isEqualTo(1L);
        assertThat(tools.findLinkedCustomer("999").linked()).isFalse();
    }

    @Test
    void listsNothingForAnUnlinkedAccountAndAtMostTen() {
        assertThat(tools.listMyCreditRequests("999").linked()).isFalse();
        for (int i = 0; i < 12; i++) {
            tools.submitCreditRequest("111", 50000.0, 24);
        }
        assertThat(tools.listMyCreditRequests("111").total()).isEqualTo(12);
        assertThat(tools.listMyCreditRequests("111").latest()).hasSize(10);
    }

    @Test
    void onlyTheBotReachesTheMcpServer() throws Exception {
        mvc.perform(initialize()).andExpect(status().isUnauthorized());
        mvc.perform(initialize().with(user("CLIENT"))).andExpect(status().isForbidden());
        mvc.perform(initialize().with(user("CONSEILLER"))).andExpect(status().isForbidden());
        mvc.perform(initialize().with(user("CHATBOT"))).andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder initialize() {
        return post("/mcp").contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                .content("""
                        {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18",
                        "capabilities":{},"clientInfo":{"name":"test","version":"1"}}}""");
    }

    private RequestPostProcessor user(String role) {
        return jwt().jwt(token -> token.claim("realm_access", Map.of("roles", List.of(role))))
                .authorities(new KeycloakRolesConverter());
    }
}
