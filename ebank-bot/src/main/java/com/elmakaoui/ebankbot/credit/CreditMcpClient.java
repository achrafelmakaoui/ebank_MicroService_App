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
import java.util.Optional;

@Service
public class CreditMcpClient {
    private static final Logger log = LoggerFactory.getLogger(CreditMcpClient.class);

    public enum Outcome { VALID, SUBMITTED, NOT_LINKED, INVALID, UNAVAILABLE }

    public record Result(Outcome outcome, String reference, String message) {
    }

    // the requests are only passed on to the AI model
    public record MyRequests(boolean linked, int total, List<Map<String, Object>> latest) {
    }

    private final List<McpSyncClient> mcpClients;
    private final JsonMapper jsonMapper;

    public CreditMcpClient(List<McpSyncClient> mcpClients, JsonMapper jsonMapper) {
        this.mcpClients = mcpClients;
        this.jsonMapper = jsonMapper;
    }

    public Result check(CreditDraft draft) {
        return call("checkCreditRequest", draft);
    }

    public Result submit(CreditDraft draft) {
        return call("submitCreditRequest", draft);
    }

    // empty when credit-service does not answer
    public Optional<MyRequests> myRequests(String discordUserId) {
        return call("listMyCreditRequests", discordUserId, Map.of("discordUserId", discordUserId), MyRequests.class);
    }

    private Result call(String tool, CreditDraft draft) {
        return call(tool, draft.discordUserId(), Map.of(
                "discordUserId", draft.discordUserId(),
                "amount", draft.amount(),
                "durationMonths", draft.durationMonths()), Result.class)
                .orElse(new Result(Outcome.UNAVAILABLE, null, null));
    }

    private <T> Optional<T> call(String tool, String discordUserId, Map<String, Object> arguments, Class<T> type) {
        try {
            CallToolResult result = creditClient().callTool(
                    CallToolRequest.builder(tool).arguments(arguments).build());
            String text = ((TextContent) result.content().getFirst()).text();
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IllegalStateException(tool + " failed: " + text);
            }
            return Optional.of(jsonMapper.readValue(text, type));
        } catch (RuntimeException e) {
            log.error("{} failed for Discord user {}", tool, discordUserId, e);
            return Optional.empty();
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
