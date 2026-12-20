package com.elmakaoui.creditservice.services;

import com.elmakaoui.creditservice.dto.ConfirmDiscordLinkDTO;
import com.elmakaoui.creditservice.dto.DiscordLinkCodeDTO;
import com.elmakaoui.creditservice.dto.DiscordLinkStatusDTO;
import com.elmakaoui.creditservice.entities.DiscordLink;
import com.elmakaoui.creditservice.entities.DiscordLinkCode;
import com.elmakaoui.creditservice.exceptions.DiscordAlreadyLinkedException;
import com.elmakaoui.creditservice.exceptions.InvalidLinkCodeException;
import com.elmakaoui.creditservice.repository.DiscordLinkCodeRepository;
import com.elmakaoui.creditservice.repository.DiscordLinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
public class DiscordLinkService {
    // no 0/O or 1/I/L, they are easy to mix up
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final DiscordLinkRepository linkRepository;
    private final DiscordLinkCodeRepository codeRepository;
    private final Duration codeValidity;
    private final SecureRandom random = new SecureRandom();

    public DiscordLinkService(DiscordLinkRepository linkRepository, DiscordLinkCodeRepository codeRepository,
                              @Value("${credit.discord.code-validity}") Duration codeValidity) {
        this.linkRepository = linkRepository;
        this.codeRepository = codeRepository;
        this.codeValidity = codeValidity;
    }

    public DiscordLinkCodeDTO createCode(Long customerId) {
        if (linkRepository.existsByCustomerId(customerId)) {
            throw new DiscordAlreadyLinkedException("A Discord account is already linked, unlink it first");
        }
        DiscordLinkCode code = codeRepository.save(
                new DiscordLinkCode(customerId, newCode(), Instant.now().plus(codeValidity)));
        return new DiscordLinkCodeDTO(code.getCode(), code.getExpiresAt());
    }

    public void confirm(ConfirmDiscordLinkDTO dto) {
        String code = dto.code().trim().toUpperCase(Locale.ROOT);
        DiscordLinkCode linkCode = codeRepository.findByCode(code)
                .filter(c -> c.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(InvalidLinkCodeException::new);
        Long customerId = linkCode.getCustomerId();
        if (linkRepository.existsByDiscordUserId(dto.discordUserId())) {
            throw new DiscordAlreadyLinkedException("This Discord account is already linked to a bank customer");
        }
        if (codeRepository.consume(code) == 0) {
            throw new InvalidLinkCodeException();
        }
        linkRepository.saveAndFlush(DiscordLink.builder()
                .customerId(customerId)
                .discordUserId(dto.discordUserId())
                .discordUsername(dto.discordUsername())
                .linkedAt(Instant.now())
                .build());
    }

    @Transactional(readOnly = true)
    public DiscordLinkStatusDTO status(Long customerId) {
        return linkRepository.findByCustomerId(customerId)
                .map(link -> new DiscordLinkStatusDTO(true, link.getDiscordUsername(), link.getLinkedAt()))
                .orElseGet(() -> new DiscordLinkStatusDTO(false, null, null));
    }

    @Transactional(readOnly = true)
    public Optional<Long> findCustomerId(String discordUserId) {
        return linkRepository.findByDiscordUserId(discordUserId).map(DiscordLink::getCustomerId);
    }

    public void unlink(Long customerId) {
        linkRepository.deleteByCustomerId(customerId);
    }

    private String newCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
