package com.elmakaoui.ebankbot.agents;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class EbankAIAgent {
    private static final Logger log = LoggerFactory.getLogger(EbankAIAgent.class);
    private final ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClient ,
                        ChatMemory chatMemory,
                        ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClient
                .defaultSystem("Vous un assistant qui se charge de répondre aux question de l'utilisation a propos des clients et des comptes bancaires, en fonction du context fourni . Si aucun contexte n'est fourni, répond avec JE NE SAIS PAS")
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(toolCallbackProvider)
                .build();
    }

    public String chat(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        // Spring AI retries /chat on its own but not streams, so retry here.
        // Only retry while nothing has been sent yet, otherwise the user would see the text twice.
        AtomicBoolean started = new AtomicBoolean(false);
        return Flux.defer(() -> chatClient.prompt(prompt)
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