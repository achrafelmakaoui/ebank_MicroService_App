package com.elmakaoui.creditservice.mcp;

import com.elmakaoui.creditservice.dto.LinkedCustomerDTO;
import com.elmakaoui.creditservice.dto.MyCreditRequestsDTO;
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

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class CreditMcpTools {
    private static final int MAX_LISTED = 10;

    private final CreditRequestService creditRequestService;
    private final DiscordLinkService discordLinkService;
    private final Validator validator;

    public CreditMcpTools(CreditRequestService creditRequestService, DiscordLinkService discordLinkService,
                          Validator validator) {
        this.creditRequestService = creditRequestService;
        this.discordLinkService = discordLinkService;
        this.validator = validator;
    }

    @McpTool(name = "checkCreditRequest",
            description = "Check a credit request before asking the customer to confirm it. It saves nothing")
    public SubmitFromDiscordResultDTO checkCreditRequest(
            @McpToolParam(description = "Id of the Discord user") String discordUserId,
            @McpToolParam(description = "Amount in MAD") Double amount,
            @McpToolParam(description = "Duration in months") Integer durationMonths) {
        return check(discordLinkService.findCustomerId(discordUserId),
                new SubmitCreditRequestDTO(amount, durationMonths));
    }

    @McpTool(name = "submitCreditRequest",
            description = "Submit a credit request for the bank customer linked to a Discord account. "
                    + "Call it only after the customer has explicitly confirmed the amount and the duration")
    public SubmitFromDiscordResultDTO submitCreditRequest(
            @McpToolParam(description = "Id of the Discord user who confirmed the request") String discordUserId,
            @McpToolParam(description = "Amount in MAD") Double amount,
            @McpToolParam(description = "Duration in months") Integer durationMonths) {
        Optional<Long> customerId = discordLinkService.findCustomerId(discordUserId);
        SubmitCreditRequestDTO dto = new SubmitCreditRequestDTO(amount, durationMonths);
        SubmitFromDiscordResultDTO check = check(customerId, dto);
        if (check.outcome() != Outcome.VALID) {
            return check;
        }
        CreditRequest request = creditRequestService.submit(customerId.orElseThrow(), dto, CreditChannel.DISCORD);
        return new SubmitFromDiscordResultDTO(Outcome.SUBMITTED, request.getReference(), null);
    }

    @McpTool(name = "findLinkedCustomer", description = "Find the bank customer linked to a Discord account")
    public LinkedCustomerDTO findLinkedCustomer(
            @McpToolParam(description = "Id of the Discord user") String discordUserId) {
        return discordLinkService.findCustomerId(discordUserId)
                .map(customerId -> new LinkedCustomerDTO(true, customerId))
                .orElseGet(() -> new LinkedCustomerDTO(false, null));
    }

    @McpTool(name = "listMyCreditRequests",
            description = "List the latest credit requests of the bank customer linked to a Discord account, "
                    + "newest first, with their status and the advisor's decision")
    public MyCreditRequestsDTO listMyCreditRequests(
            @McpToolParam(description = "Id of the Discord user who asks") String discordUserId) {
        Optional<Long> customerId = discordLinkService.findCustomerId(discordUserId);
        if (customerId.isEmpty()) {
            return new MyCreditRequestsDTO(false, 0, List.of());
        }
        List<CreditRequest> requests = creditRequestService.getByCustomer(customerId.get());
        return new MyCreditRequestsDTO(true, requests.size(),
                requests.stream().limit(MAX_LISTED).map(MyCreditRequestsDTO.Item::of).toList());
    }

    private SubmitFromDiscordResultDTO check(Optional<Long> customerId, SubmitCreditRequestDTO dto) {
        if (customerId.isEmpty()) {
            return new SubmitFromDiscordResultDTO(Outcome.NOT_LINKED, null,
                    "This Discord account is not linked to a bank customer");
        }
        // same rules as the Angular form
        String errors = validator.validate(dto).stream()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        return errors.isEmpty()
                ? new SubmitFromDiscordResultDTO(Outcome.VALID, null, null)
                : new SubmitFromDiscordResultDTO(Outcome.INVALID, null, errors);
    }
}
