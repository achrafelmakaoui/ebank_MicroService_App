package com.elmakaoui.ebankbot;

import com.elmakaoui.ebankbot.agents.EbankAIAgent;
import com.elmakaoui.ebankbot.security.KeycloakRolesConverter;
import io.modelcontextprotocol.client.McpSyncClient;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// starts the bot without Discord, Gemini, Keycloak and the other services
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.ai.openai.api-key=test",
        "discord.token=test",
        "spring.autoconfigure.exclude=com.zgamelogic.discord.components.DiscordBot",
        "spring.ai.mcp.client.enabled=false"})
@AutoConfigureMockMvc
class EbankBotApplicationTests {

    @TestConfiguration
    static class NoMcpServers {
        @Bean
        McpSyncClient mcpClient() {
            return mock(McpSyncClient.class);
        }

        @Bean
        ToolCallbackProvider mcpTools() {
            return ToolCallbackProvider.from(List.of());
        }
    }

    @Autowired
    private MockMvc mvc;
    @MockitoSpyBean
    private EbankAIAgent agent;

    @Test
    void theAssistantNeedsAClientOrAnAdvisor() throws Exception {
        mvc.perform(get("/chat")).andExpect(status().isUnauthorized());
        mvc.perform(get("/chatStream")).andExpect(status().isUnauthorized());
        mvc.perform(get("/chat").with(user("CHATBOT", null))).andExpect(status().isForbidden());
        mvc.perform(get("/chat").with(user("CLIENT", null))).andExpect(status().isForbidden());
    }

    @Test
    void eachUserHasTheirOwnConversation() throws Exception {
        doReturn("Bonjour").when(agent).chat(any(), any(), any());

        mvc.perform(get("/chat").param("conversationId", "same").with(user("CLIENT", 1L)))
                .andExpect(status().isOk())
                .andExpect(content().string("Bonjour"));

        verify(agent).customer(any());
        verify(agent).chat(any(), contains("user-1"), any());
    }

    private RequestPostProcessor user(String role, Long customerId) {
        return jwt().jwt(token -> {
            token.subject("user-" + customerId).claim("realm_access", Map.of("roles", List.of(role)));
            if (customerId != null) {
                token.claim("customerId", customerId);
            }
        }).authorities(new KeycloakRolesConverter());
    }
}
