package com.shebaledger.core.chatbot.service;

import com.shebaledger.core.entity.ChatHistory;
import com.shebaledger.core.repository.ChatHistoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PersistentChatMemory: Implements Spring AI's ChatMemory interface using PostgreSQL.
 * This ensures conversation context persists across server restarts, providing
 * a seamless experience for VSLA members interacting with ShebaBot.
 */
@Slf4j
@Service
public class PersistentChatMemory implements ChatMemory {

    private final ChatHistoryRepository repository;

    public PersistentChatMemory(ChatHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void add(String conversationId, Message message) {
        log.debug("Adding message to persistent memory for conversation: {}", conversationId);
        
        String type = message instanceof UserMessage ? "USER" :
                      message instanceof SystemMessage ? "SYSTEM" : "ASSISTANT";
        
        ChatHistory entity = ChatHistory.builder()
                .conversationId(conversationId)
                .messageType(type)
                .content(message.getContent())
                .build();
        
        repository.save(entity);
    }

    @Override
    @Transactional
    public void add(String conversationId, List<Message> messages) {
        log.debug("Adding {} messages to persistent memory for conversation: {}", messages.size(), conversationId);
        
        List<ChatHistory> entities = messages.stream().map(msg -> {
            String type = msg instanceof UserMessage ? "USER" :
                          msg instanceof SystemMessage ? "SYSTEM" : "ASSISTANT";
            
            return ChatHistory.builder()
                    .conversationId(conversationId)
                    .messageType(type)
                    .content(msg.getContent())
                    .build();
        }).collect(Collectors.toList());

        repository.saveAll(entities);
    }

    @Override
    public List<Message> get(String conversationId, int limit) {
        log.debug("Retrieving last {} messages for conversation: {}", limit, conversationId);
        
        // OPTIMIZATION: Limit at database level to prevent loading full history
        List<ChatHistory> history = repository.findByConversationIdOrderByCreatedAtDesc(conversationId, PageRequest.of(0, limit));
        
        // Reverse to get chronological order (oldest first)
        Collections.reverse(history);
        
        // Convert entities back to Spring AI Messages
        return history.stream().map(h -> {
            switch (h.getMessageType()) {
                case "USER": return new UserMessage(h.getContent());
                case "SYSTEM": return new SystemMessage(h.getContent());
                default: return new AssistantMessage(h.getContent());
            }
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void clear(String conversationId) {
        log.debug("Clearing chat memory for conversation: {}", conversationId);
        repository.deleteByConversationId(conversationId);
    }
}