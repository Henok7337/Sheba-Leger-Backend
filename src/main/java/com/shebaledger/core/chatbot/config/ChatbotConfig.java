package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ChatbotConfig: Provides the ChatMemory bean required by MessageChatMemoryAdvisor.
 *
 * CURRENT: Uses InMemoryChatMemory for quick startup and testing.
 * FUTURE: Replace with JdbcChatMemory to utilize the V3__create_chat_history_table.sql migration.
 * This will provide persistent conversation history across server restarts.
 */
@Configuration
public class ChatbotConfig {

    @Bean
    public ChatMemory chatMemory() {
        // TODO: Replace with JdbcChatMemory to persist conversations in PostgreSQL
        // This will utilize the existing chat_history table from V3__create_chat_history_table.sql
        return new InMemoryChatMemory();
    }
}