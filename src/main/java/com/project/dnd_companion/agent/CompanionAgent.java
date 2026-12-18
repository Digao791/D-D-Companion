package com.project.dnd_companion.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class CompanionAgent {

    private final ChatClient chatClient;

    public CompanionAgent(ChatClient.Builder builder,
            RulesBookTools rulesBookTools,
            @Value("classpath:prompts/companion-system.md") Resource systemPrompt) {
        this.chatClient = builder
                .defaultSystem(systemPrompt)
                .defaultTools(rulesBookTools)
                .build();
    }

    public String ask(String question) {
        return chatClient.prompt()
                .user(question)
                .call()
                .content();
    }
}