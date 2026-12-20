package com.elmakaoui.ebankbot.credit;

import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.ai.mcp.customizer.McpClientCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class CreditServiceConfig {
    static final String MCP_SERVER_NAME = "credit-service";
    private static final String MCP_CONNECTION = "credit";
    private static final String REGISTRATION_ID = "ebank-bot";

    @Bean
    public OAuth2AuthorizedClientManager botTokenManager(
            @Value("${keycloak.token-uri}") String tokenUri,
            @Value("${keycloak.client-id}") String clientId,
            @Value("${keycloak.client-secret}") String clientSecret) {
        var registrations = new InMemoryClientRegistrationRepository(
                ClientRegistration.withRegistrationId(REGISTRATION_ID)
                        .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                        .tokenUri(tokenUri)
                        .clientId(clientId)
                        .clientSecret(clientSecret)
                        .build());
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations, new InMemoryOAuth2AuthorizedClientService(registrations));
        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }

    @Bean
    public RestClient creditServiceRestClient(@Value("${credit-service.url}") String url,
                                              OAuth2AuthorizedClientManager botTokenManager) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder()
                .baseUrl(url)
                .requestFactory(requestFactory)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(botToken(botTokenManager));
                    return execution.execute(request, body);
                })
                .build();
    }

    // only the "credit" connection gets the token, the other MCP servers must not see it
    @Bean
    public McpClientCustomizer<HttpClientStreamableHttpTransport.Builder> creditMcpTokenCustomizer(
            OAuth2AuthorizedClientManager botTokenManager) {
        return (connectionName, transport) -> {
            if (MCP_CONNECTION.equals(connectionName)) {
                transport.httpRequestCustomizer((request, method, endpoint, body, context) ->
                        request.setHeader("Authorization", "Bearer " + botToken(botTokenManager)));
            }
        };
    }

    // the AI model must not submit a credit request by itself: only CreditMcpClient calls credit-service
    @Bean
    public McpToolFilter hideCreditToolsFromTheModel() {
        return (connection, tool) -> !MCP_SERVER_NAME.equals(connection.initializeResult().serverInfo().name());
    }

    private static String botToken(OAuth2AuthorizedClientManager botTokenManager) {
        OAuth2AuthorizedClient client = botTokenManager.authorize(
                OAuth2AuthorizeRequest.withClientRegistrationId(REGISTRATION_ID)
                        .principal(REGISTRATION_ID).build());
        return client.getAccessToken().getTokenValue();
    }
}
