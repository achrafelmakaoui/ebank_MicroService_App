package com.elmakaoui.ebankbot.discord;

import com.elmakaoui.ebankbot.agents.EbankAIAgent;
import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.springframework.ai.chat.prompt.Prompt;

@DiscordController
public class DiscordBot {
    private final EbankAIAgent ebankAiAgent;
    private final LinkCommand linkCommand;

    public DiscordBot(EbankAIAgent ebankAiAgent, LinkCommand linkCommand) {
        this.ebankAiAgent = ebankAiAgent;
        this.linkCommand = linkCommand;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event){
        if(!event.getAuthor().isBot()){
            String query=event.getMessage().getContentRaw();
            // empty when Discord hides the content of a server message the bot is not mentioned in
            if(query.isBlank()) return;
            String userId=event.getAuthor().getId();
            String response=linkCommand.handle(query,userId,event.getAuthor().getName())
                    .orElseGet(() -> ebankAiAgent.chat(new Prompt(query),userId));
            event.getChannel().sendMessage(response).queue();
        }
    }
}
