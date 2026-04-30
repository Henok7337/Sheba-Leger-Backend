package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.JdbcChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

@Configuration
public class ChatbotConfig {

    // DELTA: Switched to JdbcChatMemory for persistent chat history across server restarts
    @Bean
    public ChatMemory chatMemory(DataSource dataSource) {
        return new JdbcChatMemory(dataSource, "chat_history");
    }

    // DELTA: Removed default advisors to allow per-user session management
    @Bean
    public ChatClient shebaChatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("You are a financial assistant for Sheba Ledger. You analyze VSLA group data securely.")
                .build();
    }
}