package com.elmakaoui.ebankbot.customer;

import com.elmakaoui.ebankbot.credit.CreditMcpClient;
import com.elmakaoui.ebankbot.credit.CreditMcpClient.LinkedCustomer;
import com.elmakaoui.ebankbot.mcp.McpToolCaller;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class MyBankToolsTests {
    private final McpToolCaller mcp = mock(McpToolCaller.class);
    private final CreditMcpClient credit = mock(CreditMcpClient.class);
    private final MyBankToolsFactory factory = new MyBankToolsFactory(mcp, credit);

    @Test
    void readsTheAccountsOfTheVerifiedCustomer() {
        when(mcp.call(eq("ebank-service"), eq("getBankAccountsByCustomer"), eq(Map.of("customerId", 7L)), any()))
                .thenReturn(Optional.of(List.of("account")));
        when(credit.linkedCustomer("42")).thenReturn(Optional.of(new LinkedCustomer(true, 7L)));

        assertThat(factory.forCustomer(7L).getMyAccounts()).isEqualTo(List.of("account"));
        assertThat(factory.forDiscordUser("42", true).getMyAccounts()).isEqualTo(List.of("account"));
    }

    @Test
    void readsNothingWithoutAVerifiedCustomer() {
        when(credit.linkedCustomer("42")).thenReturn(Optional.of(new LinkedCustomer(false, null)));
        assertThat(factory.forDiscordUser("42", true).getMyAccounts()).asString().contains("!link");
        assertThat(factory.forDiscordUser("42", false).getMyProfile()).asString().contains("private message");

        when(credit.linkedCustomer("42")).thenReturn(Optional.empty());
        assertThat(factory.forDiscordUser("42", true).getMyProfile()).asString().contains("unavailable");
        verifyNoInteractions(mcp);
    }
}
