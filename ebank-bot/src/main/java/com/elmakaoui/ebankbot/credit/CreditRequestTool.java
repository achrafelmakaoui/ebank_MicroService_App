package com.elmakaoui.ebankbot.credit;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.Optional;

// Given to the AI model for one Discord message, and tied to its author. The model can list the
// author's requests and prepare a summary: the request itself is submitted by CreditConversation,
// when the customer clicks on "Confirmer".
public class CreditRequestTool {
    private static final String NOT_LINKED = "Refused: this Discord account is not linked. The customer must get a "
            + "code in the E-Bank web app (Credit > Discord) and send it here with !link CODE";
    private static final String PRIVATE_ONLY =
            "Refused: ask the customer to write in a private message to the bot";
    private static final String UNAVAILABLE =
            "The credit service is unavailable, ask the customer to try again later";

    private final CreditMcpClient creditMcpClient;
    private final String discordUserId;
    private final boolean privateChat;
    private CreditDraft draft;

    CreditRequestTool(CreditMcpClient creditMcpClient, String discordUserId, boolean privateChat) {
        this.creditMcpClient = creditMcpClient;
        this.discordUserId = discordUserId;
        this.privateChat = privateChat;
    }

    @Tool(description = "Prepare a credit request once the customer has given both the amount and the duration. "
            + "It does not submit anything: the customer then sees a summary with a confirm button")
    public String prepareCreditRequest(
            @ToolParam(description = "Amount in MAD, given by the customer") Double amount,
            @ToolParam(description = "Duration in months, given by the customer") Integer durationMonths) {
        if (!privateChat) {
            return PRIVATE_ONLY;
        }
        if (amount == null || durationMonths == null) {
            return "Missing value: ask the customer for the amount and the duration";
        }
        CreditDraft candidate = new CreditDraft(discordUserId, amount, durationMonths);
        CreditMcpClient.Result result = creditMcpClient.check(candidate);
        return switch (result.outcome()) {
            case VALID -> {
                draft = candidate;
                yield "Summary ready. NOT submitted: the customer must click on the Confirmer button";
            }
            case NOT_LINKED -> NOT_LINKED;
            case INVALID -> "Refused, ask for other values: " + result.message();
            default -> UNAVAILABLE;
        };
    }

    @Tool(description = "List the credit requests of the customer who is writing, newest first, with their current "
            + "status (PENDING, ACCEPTED, REJECTED) and the reason of the decision")
    public Object listMyCreditRequests() {
        if (!privateChat) {
            return PRIVATE_ONLY;
        }
        Optional<CreditMcpClient.MyRequests> requests = creditMcpClient.myRequests(discordUserId);
        if (requests.isEmpty()) {
            return UNAVAILABLE;
        }
        return requests.get().linked() ? requests.get() : NOT_LINKED;
    }

    public Optional<CreditDraft> draft() {
        return Optional.ofNullable(draft);
    }
}
