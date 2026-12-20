package com.elmakaoui.ebankbot.credit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// Keeps the summaries waiting for a click, by id of the Discord message that shows them.
@Service
public class CreditConversation {
    private static final String NO_LONGER_VALID =
            "Ce récapitulatif n'est plus valable, aucune demande n'a été déposée. Refaites votre demande.";

    private record Pending(CreditDraft draft, Instant expiresAt) {
    }

    private final Map<String, Pending> pendings = new ConcurrentHashMap<>();
    private final CreditMcpClient creditMcpClient;
    private final Duration validity;
    private final Clock clock;

    @Autowired
    public CreditConversation(CreditMcpClient creditMcpClient,
                              @Value("${credit.confirmation-validity}") Duration validity) {
        this(creditMcpClient, validity, Clock.systemUTC());
    }

    CreditConversation(CreditMcpClient creditMcpClient, Duration validity, Clock clock) {
        this.creditMcpClient = creditMcpClient;
        this.validity = validity;
        this.clock = clock;
    }

    public CreditRequestTool toolFor(String discordUserId, boolean privateChat) {
        return new CreditRequestTool(creditMcpClient, discordUserId, privateChat);
    }

    // a new summary replaces the previous one of the same customer
    public void waitForConfirmation(String messageId, CreditDraft draft) {
        Instant now = clock.instant();
        pendings.values().removeIf(pending -> pending.draft().discordUserId().equals(draft.discordUserId())
                || pending.expiresAt().isBefore(now));
        pendings.put(messageId, new Pending(draft, now.plus(validity)));
    }

    public String confirm(String messageId, String discordUserId) {
        CreditDraft draft = take(messageId, discordUserId);
        if (draft == null) {
            return NO_LONGER_VALID;
        }
        CreditMcpClient.Result result = creditMcpClient.submit(draft);
        return switch (result.outcome()) {
            case SUBMITTED -> "✅ Votre demande est enregistrée, en attente de décision.\nRéférence : **"
                    + result.reference() + "**";
            case NOT_LINKED -> "❌ Demande non déposée : votre compte Discord n'est plus associé à un client E-Bank.";
            case INVALID -> "❌ Demande non déposée : le montant ou la durée n'est pas accepté.";
            // the answer may have been lost after the request was saved
            default -> "⚠️ Le service de crédit ne répond pas. Avant de recommencer, vérifiez dans votre espace "
                    + "E-Bank (Credit > My requests) que la demande n'a pas été enregistrée.";
        };
    }

    public String cancel(String messageId, String discordUserId) {
        return take(messageId, discordUserId) == null
                ? NO_LONGER_VALID
                : "Demande annulée, rien n'a été déposé.";
    }

    // removed before submitting, so a double click submits only once
    private CreditDraft take(String messageId, String discordUserId) {
        Pending pending = pendings.get(messageId);
        if (pending == null || !pending.draft().discordUserId().equals(discordUserId)
                || !pendings.remove(messageId, pending) || !pending.expiresAt().isAfter(clock.instant())) {
            return null;
        }
        return pending.draft();
    }
}
