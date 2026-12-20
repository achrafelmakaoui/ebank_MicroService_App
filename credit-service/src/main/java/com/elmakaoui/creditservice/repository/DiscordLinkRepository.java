package com.elmakaoui.creditservice.repository;

import com.elmakaoui.creditservice.entities.DiscordLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiscordLinkRepository extends JpaRepository<DiscordLink, Long> {
    Optional<DiscordLink> findByCustomerId(Long customerId);

    Optional<DiscordLink> findByDiscordUserId(String discordUserId);

    boolean existsByCustomerId(Long customerId);

    boolean existsByDiscordUserId(String discordUserId);

    void deleteByCustomerId(Long customerId);
}
