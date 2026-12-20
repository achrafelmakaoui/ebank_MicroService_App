package com.elmakaoui.ebankbot.credit;

import com.elmakaoui.ebankbot.credit.CreditMcpClient.MyRequests;
import com.elmakaoui.ebankbot.credit.CreditMcpClient.Outcome;
import com.elmakaoui.ebankbot.credit.CreditMcpClient.Result;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditConversationTests {
    private static final CreditDraft DRAFT = new CreditDraft("42", 50000, 24);

    private final CreditMcpClient client = mock(CreditMcpClient.class);
    private final Clock clock = mock(Clock.class);
    private final CreditConversation conversation = new CreditConversation(client, Duration.ofMinutes(10), clock);
    private final Instant start = Instant.parse("2026-01-01T10:00:00Z");

    @BeforeEach
    void creditServiceAccepts() {
        when(clock.instant()).thenReturn(start);
        when(client.check(any())).thenReturn(new Result(Outcome.VALID, null, null));
        when(client.submit(any())).thenReturn(new Result(Outcome.SUBMITTED, "CR-1", null));
    }

    @Test
    void preparingASummarySubmitsNothing() {
        CreditRequestTool tool = conversation.toolFor("42", true);
        tool.prepareCreditRequest(50000.0, 24);

        assertThat(tool.draft()).contains(DRAFT);
        conversation.waitForConfirmation("m1", DRAFT);
        verify(client, never()).submit(any());
    }

    @Test
    void confirmSubmitsOnlyOnce() {
        conversation.waitForConfirmation("m1", DRAFT);

        assertThat(conversation.confirm("m1", "42")).contains("CR-1");
        assertThat(conversation.confirm("m1", "42")).contains("n'est plus valable");
        verify(client, times(1)).submit(DRAFT);
    }

    @Test
    void cancelledExpiredAndReplacedSummariesAreNotSubmitted() {
        conversation.waitForConfirmation("cancelled", DRAFT);
        conversation.cancel("cancelled", "42");
        conversation.confirm("cancelled", "42");

        conversation.waitForConfirmation("replaced", DRAFT);
        conversation.waitForConfirmation("expired", new CreditDraft("42", 60000, 24));
        conversation.confirm("replaced", "42");
        when(clock.instant()).thenReturn(start.plus(Duration.ofMinutes(11)));
        conversation.confirm("expired", "42");

        verify(client, never()).submit(any());
    }

    @Test
    void someoneElseCannotConfirm() {
        conversation.waitForConfirmation("m1", DRAFT);

        conversation.confirm("m1", "666");
        verify(client, never()).submit(any());
        assertThat(conversation.confirm("m1", "42")).contains("CR-1");
    }

    @Test
    void refusedValuesGiveNoSummary() {
        for (Outcome outcome : new Outcome[]{Outcome.NOT_LINKED, Outcome.INVALID, Outcome.UNAVAILABLE}) {
            when(client.check(any())).thenReturn(new Result(outcome, null, "reason"));
            CreditRequestTool tool = conversation.toolFor("42", true);
            assertThat(tool.prepareCreditRequest(50000.0, 24)).isNotBlank();
            assertThat(tool.draft()).isEmpty();
        }
    }

    @Test
    void listsTheRequestsOfTheAuthorInPrivateOnly() {
        MyRequests mine = new MyRequests(true, 0, List.of());
        when(client.myRequests("42")).thenReturn(Optional.of(mine));
        assertThat(conversation.toolFor("42", true).listMyCreditRequests()).isEqualTo(mine);

        clearInvocations(client);
        assertThat(conversation.toolFor("42", false).listMyCreditRequests()).asString().contains("private message");
        verifyNoInteractions(client);

        when(client.myRequests("42")).thenReturn(Optional.of(new MyRequests(false, 0, List.of())));
        assertThat(conversation.toolFor("42", true).listMyCreditRequests()).asString().contains("!link");
        when(client.myRequests("42")).thenReturn(Optional.empty());
        assertThat(conversation.toolFor("42", true).listMyCreditRequests()).asString().contains("unavailable");
    }

    @Test
    void missingValuesAndServerChannelsAreRefused() {
        CreditRequestTool privateTool = conversation.toolFor("42", true);
        privateTool.prepareCreditRequest(50000.0, null);
        assertThat(privateTool.draft()).isEmpty();

        CreditRequestTool channelTool = conversation.toolFor("42", false);
        channelTool.prepareCreditRequest(50000.0, 24);
        assertThat(channelTool.draft()).isEmpty();
    }

    @Test
    void summaryShowsTheSubmittedValues() {
        assertThat(new CreditDraft("42", 50000.456, 24).amount()).isEqualTo(50000.46);
        assertThat(DRAFT.summary().replaceAll("[\\u00a0\\u202f]", " ")).contains("50 000 MAD", "24 mois");
    }
}
