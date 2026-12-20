package com.elmakaoui.ebankbot.customer;

import com.elmakaoui.ebankbot.credit.CreditMcpClient;
import com.elmakaoui.ebankbot.credit.CreditRequestTool;
import com.elmakaoui.ebankbot.mcp.McpToolCaller;
import org.springframework.stereotype.Service;

@Service
public class MyBankToolsFactory {
    private final McpToolCaller mcp;
    private final CreditMcpClient creditMcpClient;

    public MyBankToolsFactory(McpToolCaller mcp, CreditMcpClient creditMcpClient) {
        this.mcp = mcp;
        this.creditMcpClient = creditMcpClient;
    }

    public MyBankTools forCustomer(Long customerId) {
        return new MyBankTools(mcp, () -> CustomerIdentity.of(customerId));
    }

    public MyBankTools forDiscordUser(String discordUserId, boolean privateChat) {
        return new MyBankTools(mcp, () -> identify(discordUserId, privateChat));
    }

    private CustomerIdentity identify(String discordUserId, boolean privateChat) {
        if (!privateChat) {
            return CustomerIdentity.refused(CreditRequestTool.PRIVATE_ONLY);
        }
        return creditMcpClient.linkedCustomer(discordUserId)
                .map(link -> link.linked()
                        ? CustomerIdentity.of(link.customerId())
                        : CustomerIdentity.refused(CreditRequestTool.NOT_LINKED))
                .orElseGet(() -> CustomerIdentity.refused(CreditRequestTool.UNAVAILABLE));
    }
}
