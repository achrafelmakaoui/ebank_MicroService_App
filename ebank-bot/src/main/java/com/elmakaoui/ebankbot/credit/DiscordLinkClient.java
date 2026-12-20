package com.elmakaoui.ebankbot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Service
public class DiscordLinkClient {
    private static final Logger log = LoggerFactory.getLogger(DiscordLinkClient.class);

    public enum Result { LINKED, INVALID_CODE, ALREADY_LINKED, UNAVAILABLE }

    private record LinkRequest(String code, String discordUserId, String discordUsername) {
    }

    private final RestClient creditServiceRestClient;

    public DiscordLinkClient(RestClient creditServiceRestClient) {
        this.creditServiceRestClient = creditServiceRestClient;
    }

    public Result link(String code, String discordUserId, String discordUsername) {
        try {
            creditServiceRestClient.post()
                    .uri("/discord-links")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new LinkRequest(code, discordUserId, discordUsername))
                    .retrieve()
                    .toBodilessEntity();
            return Result.LINKED;
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.BadRequest e) {
            return Result.INVALID_CODE;
        } catch (HttpClientErrorException.Conflict e) {
            return Result.ALREADY_LINKED;
        } catch (RuntimeException e) {
            // credit-service or Keycloak is down, or the bot's credentials are wrong
            log.error("Could not link Discord user {}: {}", discordUserId, e.toString());
            return Result.UNAVAILABLE;
        }
    }
}
