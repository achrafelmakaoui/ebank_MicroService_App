package com.elmakaoui.ebankbot.credit;

import com.elmakaoui.ebankbot.credit.CreditMcpClient.Outcome;
import com.elmakaoui.ebankbot.mcp.McpToolCaller;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Implementation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditMcpClientTests {
    private final McpSyncClient customer = mock(McpSyncClient.class);
    private final McpSyncClient credit = mock(McpSyncClient.class);
    private final CreditMcpClient client = new CreditMcpClient(
            new McpToolCaller(List.of(customer, credit), JsonMapper.shared()));

    @BeforeEach
    void servers() {
        when(customer.getServerInfo()).thenReturn(Implementation.builder("customer-service", "1").build());
        when(credit.getServerInfo()).thenReturn(Implementation.builder("credit-service", "1").build());
    }

    @Test
    void callsTheToolOfCreditService() {
        answer("{\"outcome\":\"SUBMITTED\",\"reference\":\"CR-1\",\"message\":null}", false);

        var result = client.submit(new CreditDraft("42", 50000, 24));

        assertThat(result.outcome()).isEqualTo(Outcome.SUBMITTED);
        assertThat(result.reference()).isEqualTo("CR-1");
        var request = ArgumentCaptor.forClass(CallToolRequest.class);
        verify(credit).callTool(request.capture());
        assertThat(request.getValue().arguments()).containsEntry("discordUserId", "42");
        verify(customer, never()).callTool(any());
    }

    @Test
    void readsTheRequestsOfTheCustomer() {
        answer("{\"linked\":true,\"total\":1,\"latest\":[{\"reference\":\"CR-1\",\"status\":\"PENDING\"}]}", false);
        assertThat(client.myRequests("42")).get().satisfies(mine -> {
            assertThat(mine.linked()).isTrue();
            assertThat(mine.latest().getFirst()).containsEntry("reference", "CR-1");
        });
        answer("boom", true);
        assertThat(client.myRequests("42")).isEmpty();
    }

    @Test
    void anyFailureIsReportedAsUnavailable() {
        answer("boom", true);
        assertThat(client.submit(new CreditDraft("42", 50000, 24)).outcome()).isEqualTo(Outcome.UNAVAILABLE);

        when(credit.callTool(any())).thenThrow(new RuntimeException("connection refused"));
        assertThat(client.submit(new CreditDraft("42", 50000, 24)).outcome()).isEqualTo(Outcome.UNAVAILABLE);
    }

    private void answer(String text, boolean error) {
        when(credit.callTool(any())).thenReturn(
                CallToolResult.builder().addTextContent(text).isError(error).build());
    }
}
