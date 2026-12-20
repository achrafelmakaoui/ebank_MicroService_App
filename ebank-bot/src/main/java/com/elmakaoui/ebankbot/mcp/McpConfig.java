package com.elmakaoui.ebankbot.mcp;

import com.elmakaoui.ebankbot.security.BotToken;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.ai.mcp.customizer.McpClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {

    // the MCP servers only accept the service account of the bot
    @Bean
    public McpClientCustomizer<HttpClientStreamableHttpTransport.Builder> mcpTokenCustomizer(BotToken botToken) {
        return (connectionName, transport) -> transport.httpRequestCustomizer(
                (request, method, endpoint, body, context) ->
                        request.setHeader("Authorization", "Bearer " + botToken.value()));
    }

    // the AI model must not submit a credit request by itself: only CreditMcpClient calls credit-service
    @Bean
    public McpToolFilter hideCreditToolsFromTheModel() {
        return (connection, tool) ->
                !McpToolCaller.CREDIT_SERVICE.equals(connection.initializeResult().serverInfo().name());
    }
}
