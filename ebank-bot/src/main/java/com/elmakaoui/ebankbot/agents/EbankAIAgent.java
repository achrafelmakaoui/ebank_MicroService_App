package com.elmakaoui.ebankbot.agents;

import com.elmakaoui.ebankbot.credit.CreditRequestTool;
import com.elmakaoui.ebankbot.customer.MyBankTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class EbankAIAgent {
    private static final Logger log = LoggerFactory.getLogger(EbankAIAgent.class);
    private static final String SYSTEM = "Vous un assistant qui se charge de répondre aux question de l'utilisation a propos des clients et des comptes bancaires, en fonction du context fourni . Si aucun contexte n'est fourni, répond avec JE NE SAIS PAS";
    private static final String CUSTOMER_SYSTEM = SYSTEM + """


            Vous parlez à un client de la banque. Vous n'avez accès qu'à ses propres comptes (getMyAccounts) et à son
            propre profil (getMyProfile), jamais à ceux des autres clients.
            """;
    private static final String DISCORD_SYSTEM = CUSTOMER_SYSTEM + """

            Vous aidez aussi le client à préparer une demande de crédit.
            - Demandez le montant (en MAD) puis la durée (en mois). N'inventez jamais une valeur manquante.
            - Quand le client a donné les deux, appelez prepareCreditRequest. Appelez-le de nouveau s'il change une valeur.
            - Vous ne pouvez pas déposer la demande : seul le bouton Confirmer du récapitulatif le fait.
              Ne dites jamais qu'elle est déposée tant que sa référence n'apparaît pas dans la conversation.
            - Si le client demande où en sont ses demandes, appelez listMyCreditRequests à chaque fois : le statut a pu
              changer depuis le dernier message. Donnez la référence, le montant, le statut (en attente, acceptée,
              refusée) et le motif de la décision. Vous n'avez accès qu'aux demandes de ce client.
            - Si un outil refuse, expliquez la raison au client en français.
            """;
    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final ToolCallbackProvider mcpTools;

    // who the model talks to decides which tools it gets
    public record Audience(String system, List<Object> tools) {
    }

    public EbankAIAgent(ChatClient.Builder chatClient ,
                        ChatMemory chatMemory,
                        ToolCallbackProvider toolCallbackProvider) {
        this.chatMemory = chatMemory;
        this.mcpTools = toolCallbackProvider;
        this.chatClient = chatClient
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    // advisors can read and create every customer and account
    public Audience advisor() {
        return new Audience(SYSTEM, List.of(mcpTools));
    }

    public Audience customer(MyBankTools bankTools) {
        return new Audience(CUSTOMER_SYSTEM, List.of(bankTools));
    }

    public Audience discordUser(MyBankTools bankTools, CreditRequestTool creditTool) {
        return new Audience(DISCORD_SYSTEM, List.of(bankTools, creditTool));
    }

    public String chat(Prompt prompt, String conversationId, Audience audience) {
        return chatClient.prompt(prompt)
                .system(audience.system())
                .tools(audience.tools().toArray())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    // lets the model know what happened outside of the chat, when the customer clicked on a button
    public void remember(String conversationId, String event) {
        chatMemory.add(conversationId, new AssistantMessage(event));
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId, Audience audience) {
        // Spring AI retries /chat on its own but not streams, so retry here.
        // Only retry while nothing has been sent yet, otherwise the user would see the text twice.
        AtomicBoolean started = new AtomicBoolean(false);
        return Flux.defer(() -> chatClient.prompt(prompt)
                        .system(audience.system())
                        .tools(audience.tools().toArray())
                        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                        .stream()
                        .content())
                .doOnNext(token -> started.set(true))
                .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                        .filter(error -> !started.get())
                        .doBeforeRetry(signal -> log.warn("chatStream attempt {} failed, retrying: {}",
                                signal.totalRetries() + 1, signal.failure().toString()))
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .doOnError(error -> log.error("chatStream failed for conversation {}", conversationId, error));
    }
}