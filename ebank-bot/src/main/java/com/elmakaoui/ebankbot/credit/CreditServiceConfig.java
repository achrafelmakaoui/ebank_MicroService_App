package com.elmakaoui.ebankbot.credit;

import com.elmakaoui.ebankbot.security.BotToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class CreditServiceConfig {

    @Bean
    public RestClient creditServiceRestClient(@Value("${credit-service.url}") String url, BotToken botToken) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder()
                .baseUrl(url)
                .requestFactory(requestFactory)
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(botToken.value());
                    return execution.execute(request, body);
                })
                .build();
    }
}
