package com.elmakaoui.creditservice.mcp;

import com.elmakaoui.creditservice.dto.SubmitCreditRequestDTO;
import com.elmakaoui.creditservice.dto.SubmitFromDiscordResultDTO;
import com.elmakaoui.creditservice.dto.SubmitFromDiscordResultDTO.Outcome;
import com.elmakaoui.creditservice.entities.CreditRequest;
import com.elmakaoui.creditservice.enums.CreditChannel;
import com.elmakaoui.creditservice.services.CreditRequestService;
import com.elmakaoui.creditservice.services.DiscordLinkService;
import jakarta.validation.Validator;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class CreditMcpTools {
    private final CreditRequestService creditRequestService;
    private final DiscordLinkService discordLinkService;
    private final Validator validator;

    public CreditMcpTools(CreditRequestService creditRequestService, DiscordLinkService discordLinkService,
                          Validator validator) {
        this.creditRequestService = creditRequestService;
        this.discordLinkService = discordLinkService;
        this.validator = validator;
    }

    @McpTool(name = "submitCreditRequest",
            description = "Submit a credit request for the bank customer linked to a Discord account. "
                    + "Call it only after the customer has explicitly confirmed the amount and the duration")
    public SubmitFromDiscordResultDTO submitCreditRequest(
            @McpToolParam(description = "Id of the Discord user who confirmed the request") String discordUserId,
            @McpToolParam(description = "Amount in MAD") Double amount,
            @McpToolParam(description = "Duration in months") Integer durationMonths) {
        Optional<Long> customerId = discordLinkService.findCustomerId(discordUserId);
        if (customerId.isEmpty()) {
            return new SubmitFromDiscordResultDTO(Outcome.NOT_LINKED, null,
                    "This Discord account is not linked to a bank customer");
        }
        // same rules as the Angular form
        SubmitCreditRequestDTO dto = new SubmitCreditRequestDTO(amount, durationMonths);
        String errors = validator.validate(dto).stream()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        if (!errors.isEmpty()) {
            return new SubmitFromDiscordResultDTO(Outcome.INVALID, null, errors);
        }
        CreditRequest request = creditRequestService.submit(customerId.get(), dto, CreditChannel.DISCORD);
        return new SubmitFromDiscordResultDTO(Outcome.SUBMITTED, request.getReference(), null);
    }
}
