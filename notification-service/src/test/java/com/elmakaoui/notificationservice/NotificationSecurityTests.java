package com.elmakaoui.notificationservice;

import com.elmakaoui.notificationservice.entities.Notification;
import com.elmakaoui.notificationservice.enums.NotificationType;
import com.elmakaoui.notificationservice.repository.NotificationRepository;
import com.elmakaoui.notificationservice.security.KeycloakRolesConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.kafka.listener.auto-startup=false",
        "spring.datasource.url=jdbc:h2:mem:notification-security-test"})
@AutoConfigureMockMvc
class NotificationSecurityTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private NotificationRepository repository;
    private Long idOfCustomer1;

    @BeforeEach
    void oneNotificationPerCustomer() {
        repository.deleteAll();
        idOfCustomer1 = save(1L);
        save(2L);
    }

    @Test
    void everythingNeedsAToken() throws Exception {
        mvc.perform(get("/notifications/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/notifications/me/unread-count")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/notifications/me/read-all")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/notifications/" + idOfCustomer1 + "/read")).andExpect(status().isUnauthorized());
    }

    @Test
    void advisorAndUserWithoutCustomerAreRefused() throws Exception {
        mvc.perform(get("/notifications/me").with(user("CONSEILLER", null))).andExpect(status().isForbidden());
        mvc.perform(get("/notifications/me").with(user("CLIENT", null))).andExpect(status().isForbidden());
    }

    @Test
    void clientOnlySeesOwnNotifications() throws Exception {
        mvc.perform(get("/notifications/me").with(user("CLIENT", 1L))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerId").value(1));
    }

    @Test
    void clientCannotMarkAnotherCustomersNotification() throws Exception {
        mvc.perform(patch("/notifications/" + idOfCustomer1 + "/read").with(user("CLIENT", 2L)))
                .andExpect(status().isNotFound());
        expectUnread(1L, 1);
        mvc.perform(patch("/notifications/" + idOfCustomer1 + "/read").with(user("CLIENT", 1L)))
                .andExpect(status().isOk());
        expectUnread(1L, 0);
    }

    @Test
    void readAllOnlyTouchesOwnNotifications() throws Exception {
        mvc.perform(patch("/notifications/me/read-all").with(user("CLIENT", 2L)))
                .andExpect(jsonPath("$.updated").value(1));
        expectUnread(2L, 0);
        expectUnread(1L, 1);
    }

    private void expectUnread(Long customerId, int count) throws Exception {
        mvc.perform(get("/notifications/me/unread-count").with(user("CLIENT", customerId)))
                .andExpect(jsonPath("$.count").value(count));
    }

    private Long save(Long customerId) {
        return repository.save(Notification.builder()
                .eventId(UUID.randomUUID().toString()).customerId(customerId).reference("CR-TEST")
                .type(NotificationType.CREDIT_ACCEPTED).title("title").message("message")
                .createdAt(Instant.now()).build()).getId();
    }

    private RequestPostProcessor user(String role, Long customerId) {
        return jwt().jwt(token -> {
            token.claim("realm_access", Map.of("roles", List.of(role)));
            if (customerId != null) {
                token.claim("customerId", customerId);
            }
        }).authorities(new KeycloakRolesConverter());
    }
}
