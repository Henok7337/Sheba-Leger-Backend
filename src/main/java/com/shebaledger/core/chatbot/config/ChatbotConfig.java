package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatbotConfig {

    // DELTA: Added persistent/in-memory conversation state for the agent
    @Bean
    public ChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    // DELTA: Configured the ChatClient builder with the Memory Advisor
    @Bean
    public ChatClient shebaChatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultAdvisors(
                        // Keeps the last 10 messages in context to save tokens
                        new MessageChatMemoryAdvisor(chatMemory, "default_session", 10)
                )
                .defaultSystem("You are a financial assistant for Sheba Ledger. You analyze VSLA group data securely.")
                .build();
    }
}