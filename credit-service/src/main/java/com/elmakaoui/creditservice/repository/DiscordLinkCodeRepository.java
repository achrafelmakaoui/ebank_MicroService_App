package com.elmakaoui.creditservice.repository;

import com.elmakaoui.creditservice.entities.DiscordLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DiscordLinkCodeRepository extends JpaRepository<DiscordLinkCode, Long> {
    Optional<DiscordLinkCode> findByCode(String code);

    // returns 0 when someone else has just used the code
    @Modifying
    @Query("delete from DiscordLinkCode c where c.code = :code")
    int consume(@Param("code") String code);
}
