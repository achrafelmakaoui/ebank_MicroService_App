package com.elmakaoui.ebankbot.credit;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

// a request the customer has not confirmed yet, it only exists in the bot
public record CreditDraft(String discordUserId, double amount, int durationMonths) {

    public CreditDraft {
        amount = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public String summary() {
        return "**Récapitulatif de votre demande de crédit**\n"
                + "• Montant : " + NumberFormat.getNumberInstance(Locale.FRANCE).format(amount) + " MAD\n"
                + "• Durée : " + durationMonths + " mois\n"
                + "Confirmez-vous le dépôt de cette demande ?";
    }
}
