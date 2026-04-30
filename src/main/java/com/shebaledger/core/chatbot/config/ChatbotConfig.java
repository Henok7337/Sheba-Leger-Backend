package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.jdbc.PostgresJdbcChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * ChatbotConfig: Provides the ChatMemory bean required by MessageChatMemoryAdvisor.
 *
 * This uses the PostgreSQL-backed chat memory implementation so conversation state
 * survives application restarts and restarts of the local AI engine.
 */
@Configuration
public class ChatbotConfig {

    @Bean
    public ChatMemory chatMemory(JdbcTemplate jdbcTemplate) {
        return new PostgresJdbcChatMemory(jdbcTemplate);
    }
}