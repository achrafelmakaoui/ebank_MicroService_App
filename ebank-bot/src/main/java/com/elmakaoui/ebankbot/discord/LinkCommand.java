package com.elmakaoui.ebankbot.discord;

import com.elmakaoui.ebankbot.credit.DiscordLinkClient;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// "!link CODE": answered here, never sent to the AI model
@Component
public class LinkCommand {
    // the optional part is the bot's mention, needed in a server channel
    private static final Pattern COMMAND =
            Pattern.compile("^(?:<@!?\\d+>\\s*)?!link(?:\\s+(.*))?$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9]{8}");

    private final DiscordLinkClient discordLinkClient;

    public LinkCommand(DiscordLinkClient discordLinkClient) {
        this.discordLinkClient = discordLinkClient;
    }

    // empty when the message is not a !link command
    public Optional<String> handle(String message, String discordUserId, String discordUsername) {
        Matcher matcher = COMMAND.matcher(message.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        String code = matcher.group(1) == null ? "" : matcher.group(1).trim();
        if (!CODE.matcher(code).matches()) {
            return Optional.of("Pour associer votre compte, envoyez `!link CODE` avec le code à 8 caractères "
                    + "affiché dans votre espace E-Bank (Credit > Discord).");
        }
        return Optional.of(switch (discordLinkClient.link(code, discordUserId, discordUsername)) {
            case LINKED -> "✅ Votre compte Discord est maintenant associé à votre compte E-Bank.";
            case INVALID_CODE -> "❌ Ce code est invalide ou a expiré. Générez-en un nouveau dans votre espace E-Bank.";
            case ALREADY_LINKED -> "⚠️ Ce compte Discord est déjà associé à un client E-Bank. "
                    + "Pour en changer, dissociez-le d'abord depuis l'espace E-Bank.";
            case UNAVAILABLE -> "Le service est indisponible pour le moment, réessayez plus tard.";
        });
    }
}
