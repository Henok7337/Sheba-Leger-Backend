package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ChatbotConfig: Provides the ChatMemory bean required by MessageChatMemoryAdvisor.
 *
 * NOTE: The current Spring AI dependency version in this project does not expose a
 * JDBC-backed Postgres chat memory implementation, so we use a bounded in-memory
 * memory implementation and enforce a strict retention cap.
 */
@Configuration
public class ChatbotConfig {

    @Bean
    public ChatMemory chatMemory() {
        return new BoundedChatMemory(20);
    }

    private static class BoundedChatMemory implements ChatMemory {

        private final int maxMessages;
        private final Map<String, Deque<Message>> store = new ConcurrentHashMap<>();

        BoundedChatMemory(int maxMessages) {
            this.maxMessages = maxMessages;
        }

        @Override
        public void add(String conversationId, Message message) {
            store.computeIfAbsent(conversationId, id -> new ArrayDeque<>())
                    .addLast(message);
            trim(conversationId);
        }

        @Override
        public void add(String conversationId, List<Message> messages) {
            store.computeIfAbsent(conversationId, id -> new ArrayDeque<>())
                    .addAll(messages);
            trim(conversationId);
        }

        @Override
        public List<Message> get(String conversationId, int limit) {
            Deque<Message> messages = store.get(conversationId);
            if (messages == null || messages.isEmpty()) {
                return List.of();
            }
            int start = Math.max(0, messages.size() - Math.min(limit, messages.size()));
            return messages.stream().skip(start).toList();
        }

        @Override
        public void clear(String conversationId) {
            store.remove(conversationId);
        }

        private void trim(String conversationId) {
            Deque<Message> messages = store.get(conversationId);
            if (messages == null) {
                return;
            }
            while (messages.size() > maxMessages) {
                messages.pollFirst();
            }
        }
    }
}