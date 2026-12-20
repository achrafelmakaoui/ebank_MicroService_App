package com.elmakaoui.creditservice.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(new KeycloakRolesConverter());

        return http
                // no cookies, no session: every request carries its own token
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // the H2 console uses frames
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info", "/h2-console/**",
                                "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/credit-requests").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credit-requests/me").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credit-requests/dashboard").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.GET, "/credit-requests/{reference}").hasAnyRole("CLIENT", "CONSEILLER")
                        .requestMatchers("/discord-links/me/**").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.POST, "/discord-links").hasRole("CHATBOT")
                        .requestMatchers("/mcp").hasRole("CHATBOT")
                        .anyRequest().hasRole("CONSEILLER"))
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)))
                .build();
    }
}
