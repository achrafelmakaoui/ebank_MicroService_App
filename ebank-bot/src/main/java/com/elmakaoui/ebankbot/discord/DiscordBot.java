package com.elmakaoui.ebankbot.discord;

import com.elmakaoui.ebankbot.agents.EbankAIAgent;
import com.elmakaoui.ebankbot.credit.CreditConversation;
import com.elmakaoui.ebankbot.credit.CreditDraft;
import com.elmakaoui.ebankbot.credit.CreditRequestTool;
import com.elmakaoui.ebankbot.customer.MyBankToolsFactory;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.utils.SplitUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BinaryOperator;

@DiscordController
public class DiscordBot {
    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);
    private static final String CONFIRM = "credit-confirm";
    private static final String CANCEL = "credit-cancel";

    private final EbankAIAgent ebankAiAgent;
    private final LinkCommand linkCommand;
    private final CreditConversation creditConversation;
    private final MyBankToolsFactory myBankTools;
    // JDA delivers all events on one thread: slow work there would make other users' clicks time out
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    // the messages of one user are answered one at a time
    private final Map<String, Lock> userLocks = new ConcurrentHashMap<>();

    public DiscordBot(EbankAIAgent ebankAiAgent, LinkCommand linkCommand, CreditConversation creditConversation,
                      MyBankToolsFactory myBankTools) {
        this.ebankAiAgent = ebankAiAgent;
        this.linkCommand = linkCommand;
        this.creditConversation = creditConversation;
        this.myBankTools = myBankTools;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String query = event.getMessage().getContentRaw();
        // empty when Discord hides the content of a server message the bot is not mentioned in
        if (query.isBlank()) return;
        String userId = event.getAuthor().getId();
        inBackground(userId, () -> answer(event, query, userId));
    }

    private void answer(MessageReceivedEvent event, String query, String userId) {
        Optional<String> linkAnswer = linkCommand.handle(query, userId, event.getAuthor().getName());
        if (linkAnswer.isPresent()) {
            send(event.getChannel(), linkAnswer.get());
        } else {
            askAgent(event, query, userId);
        }
    }

    private void askAgent(MessageReceivedEvent event, String query, String userId) {
        MessageChannel channel = event.getChannel();
        channel.sendTyping().queue();
        boolean privateChat = !event.isFromGuild();
        // a separate memory, so private answers are not repeated in a server channel
        String conversationId = privateChat ? conversationId(userId) : conversationId(userId) + ":" + channel.getId();
        CreditRequestTool creditTool = creditConversation.toolFor(userId, privateChat);
        String answer;
        try {
            answer = ebankAiAgent.chat(new Prompt(query), conversationId,
                    ebankAiAgent.discordUser(myBankTools.forDiscordUser(userId, privateChat), creditTool));
        } catch (RuntimeException e) {
            log.error("The AI model did not answer Discord user {}", userId, e);
            send(channel, "Désolé, je ne peux pas répondre pour le moment. Réessayez plus tard.");
            return;
        }
        Optional<CreditDraft> draft = creditTool.draft();
        if (draft.isPresent()) {
            // written by the code, not by the model: what is shown is what will be submitted
            channel.sendMessage(draft.get().summary())
                    .setComponents(ActionRow.of(Button.success(CONFIRM, "Confirmer"), Button.danger(CANCEL, "Annuler")))
                    .queue(message -> creditConversation.waitForConfirmation(message.getId(), draft.get()));
        } else if (answer != null && !answer.isBlank()) {
            send(channel, answer);
        }
    }

    @DiscordMapping(Id = CONFIRM)
    public void confirm(ButtonInteractionEvent event) {
        answerClick(event, "⏳ Dépôt de la demande...", creditConversation::confirm);
    }

    @DiscordMapping(Id = CANCEL)
    public void cancel(ButtonInteractionEvent event) {
        answerClick(event, "⏳ Annulation...", creditConversation::cancel);
    }

    private void answerClick(ButtonInteractionEvent event, String waiting, BinaryOperator<String> action) {
        String userId = event.getUser().getId();
        String summary = event.getMessage().getContentRaw();
        // Discord wants an answer within 3 seconds; this one also removes the buttons
        event.editMessage(summary + "\n\n" + waiting).setComponents().queue();
        inBackground(userId, () -> {
            String result = action.apply(event.getMessageId(), userId);
            event.getHook().editOriginal(summary + "\n\n" + result).queue();
            ebankAiAgent.remember(conversationId(userId), result);
        });
    }

    private void inBackground(String userId, Runnable work) {
        Lock lock = userLocks.computeIfAbsent(userId, id -> new ReentrantLock(true));
        executor.execute(() -> {
            lock.lock();
            try {
                work.run();
            } catch (RuntimeException e) {
                log.error("Could not answer Discord user {}", userId, e);
            } finally {
                lock.unlock();
            }
        });
    }

    private static void send(MessageChannel channel, String text) {
        SplitUtil.split(text, Message.MAX_CONTENT_LENGTH, true,
                        SplitUtil.Strategy.NEWLINE, SplitUtil.Strategy.WHITESPACE, SplitUtil.Strategy.ANYWHERE)
                .forEach(part -> channel.sendMessage(part).queue());
    }

    private static String conversationId(String userId) {
        return "discord:" + userId;
    }
}
