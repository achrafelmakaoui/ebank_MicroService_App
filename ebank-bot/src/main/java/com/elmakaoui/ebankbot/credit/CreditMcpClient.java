package com.elmakaoui.ebankbot.credit;

import com.elmakaoui.ebankbot.mcp.McpToolCaller;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CreditMcpClient {

    public enum Outcome { VALID, SUBMITTED, NOT_LINKED, INVALID, UNAVAILABLE }

    public record Result(Outcome outcome, String reference, String message) {
    }

    // the requests are only passed on to the AI model
    public record MyRequests(boolean linked, int total, List<Map<String, Object>> latest) {
    }

    public record LinkedCustomer(boolean linked, Long customerId) {
    }

    private final McpToolCaller mcp;

    public CreditMcpClient(McpToolCaller mcp) {
        this.mcp = mcp;
    }

    public Result check(CreditDraft draft) {
        return call("checkCreditRequest", draft);
    }

    public Result submit(CreditDraft draft) {
        return call("submitCreditRequest", draft);
    }

    // empty when credit-service does not answer
    public Optional<MyRequests> myRequests(String discordUserId) {
        return mcp.call(McpToolCaller.CREDIT_SERVICE, "listMyCreditRequests",
                Map.of("discordUserId", discordUserId), new TypeReference<MyRequests>() {
                });
    }

    // empty when credit-service does not answer
    public Optional<LinkedCustomer> linkedCustomer(String discordUserId) {
        return mcp.call(McpToolCaller.CREDIT_SERVICE, "findLinkedCustomer",
                Map.of("discordUserId", discordUserId), new TypeReference<LinkedCustomer>() {
                });
    }

    private Result call(String tool, CreditDraft draft) {
        return mcp.call(McpToolCaller.CREDIT_SERVICE, tool, Map.of(
                        "discordUserId", draft.discordUserId(),
                        "amount", draft.amount(),
                        "durationMonths", draft.durationMonths()), new TypeReference<Result>() {
                })
                .orElse(new Result(Outcome.UNAVAILABLE, null, null));
    }
}
