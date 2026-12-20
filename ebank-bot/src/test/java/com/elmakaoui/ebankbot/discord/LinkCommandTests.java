package com.elmakaoui.ebankbot.discord;

import com.elmakaoui.ebankbot.credit.DiscordLinkClient;
import com.elmakaoui.ebankbot.credit.DiscordLinkClient.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LinkCommandTests {
    private final DiscordLinkClient client = mock(DiscordLinkClient.class);
    private final LinkCommand command = new LinkCommand(client);

    @ParameterizedTest
    @ValueSource(strings = {"!link ABCD2345", "  !LINK   ABCD2345 ", "<@123> !link ABCD2345"})
    void sendsTheCodeWithTheAuthor(String message) {
        when(client.link("ABCD2345", "42", "achraf")).thenReturn(Result.LINKED);
        assertThat(command.handle(message, "42", "achraf")).get().asString().contains("associé");
        verify(client).link("ABCD2345", "42", "achraf");
    }

    @ParameterizedTest
    @ValueSource(strings = {"!link", "!link abc", "!link ABCD2345 please", "!link ../../x"})
    void badCodeShowsTheUsageWithoutCallingTheService(String message) {
        assertThat(command.handle(message, "42", "achraf")).get().asString().contains("!link CODE");
        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @ValueSource(strings = {"bonjour", "!linked ABCD2345", "comment utiliser !link ?"})
    void otherMessagesGoToTheAgent(String message) {
        assertThat(command.handle(message, "42", "achraf")).isEmpty();
        verifyNoInteractions(client);
    }

    @Test
    void everyFailureHasAnAnswer() {
        for (Result result : Result.values()) {
            when(client.link(any(), any(), any())).thenReturn(result);
            assertThat(command.handle("!link ABCD2345", "42", "achraf")).get().asString().isNotBlank();
        }
    }
}
