package com.elmakaoui.ebankbot.mcp;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;

// Calls an MCP tool from the code of the bot, not from the AI model.
@Component
public class McpToolCaller {
    public static final String CREDIT_SERVICE = "credit-service";
    public static final String CUSTOMER_SERVICE = "customer-service";
    public static final String EBANK_SERVICE = "ebank-service";
    private static final Logger log = LoggerFactory.getLogger(McpToolCaller.class);

    private final List<McpSyncClient> mcpClients;
    private final JsonMapper jsonMapper;

    public McpToolCaller(List<McpSyncClient> mcpClients, JsonMapper jsonMapper) {
        this.mcpClients = mcpClients;
        this.jsonMapper = jsonMapper;
    }

    // empty when the service does not answer
    public <T> Optional<T> call(String server, String tool, Map<String, Object> arguments, TypeReference<T> type) {
        try {
            CallToolResult result = client(server).callTool(
                    CallToolRequest.builder(tool).arguments(arguments).build());
            String text = ((TextContent) result.content().getFirst()).text();
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IllegalStateException(text);
            }
            return Optional.of(jsonMapper.readValue(text, type));
        } catch (RuntimeException e) {
            log.error("MCP tool {} of {} failed", tool, server, e);
            return Optional.empty();
        }
    }

    private McpSyncClient client(String server) {
        return mcpClients.stream()
                .filter(client -> client.getServerInfo() != null && server.equals(client.getServerInfo().name()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Not connected to the MCP server of " + server));
    }
}
