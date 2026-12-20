package com.elmakaoui.ebankbot.credit;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

@Service
public class CreditMcpClient {
    private static final Logger log = LoggerFactory.getLogger(CreditMcpClient.class);

    public enum Outcome { SUBMITTED, NOT_LINKED, INVALID, UNAVAILABLE }

    public record SubmitResult(Outcome outcome, String reference, String message) {
    }

    private final List<McpSyncClient> mcpClients;
    private final JsonMapper jsonMapper;

    public CreditMcpClient(List<McpSyncClient> mcpClients, JsonMapper jsonMapper) {
        this.mcpClients = mcpClients;
        this.jsonMapper = jsonMapper;
    }

    // discordUserId must come from the Discord event, never from the text of a message
    public SubmitResult submit(String discordUserId, double amount, int durationMonths) {
        try {
            CallToolResult result = creditClient().callTool(CallToolRequest.builder("submitCreditRequest")
                    .arguments(Map.of(
                            "discordUserId", discordUserId,
                            "amount", amount,
                            "durationMonths", durationMonths))
                    .build());
            String text = ((TextContent) result.content().getFirst()).text();
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IllegalStateException("submitCreditRequest failed: " + text);
            }
            return jsonMapper.readValue(text, SubmitResult.class);
        } catch (RuntimeException e) {
            log.error("Could not submit the credit request of Discord user {}", discordUserId, e);
            return new SubmitResult(Outcome.UNAVAILABLE, null, null);
        }
    }

    private McpSyncClient creditClient() {
        return mcpClients.stream()
                .filter(client -> client.getServerInfo() != null
                        && CreditServiceConfig.MCP_SERVER_NAME.equals(client.getServerInfo().name()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Not connected to the MCP server of credit-service"));
    }
}
