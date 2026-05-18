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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/**
 * PersistentChatMemory: Implements Spring AI's ChatMemory interface using PostgreSQL.
 * This ensures conversation context persists across server restarts, providing
 * a seamless experience for VSLA members interacting with ShebaBot.
 */
@Slf4j
@Service
public class PersistentChatMemory implements ChatMemory {

    private static final int MAX_RAW_MESSAGES = 4;
    private static final int MAX_SUMMARY_CHARS = 1000;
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
        log.debug("Retrieving conversation history for conversation: {} with requested limit: {}", conversationId, limit);

        List<ChatHistory> history = repository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        if (history.isEmpty()) {
            return Collections.emptyList();
        }

        int requestedLimit = Math.max(1, limit);
        if (history.size() <= requestedLimit) {
            return history.stream().map(h -> {
                switch (h.getMessageType()) {
                    case "USER": return new UserMessage(h.getContent());
                    case "SYSTEM": return new SystemMessage(h.getContent());
                    default: return new AssistantMessage(h.getContent());
                }
            }).collect(Collectors.toList());
        }

        int rawLimit = Math.min(requestedLimit, MAX_RAW_MESSAGES);
        List<Message> messages = new ArrayList<>();

        List<ChatHistory> olderMessages = history.subList(0, history.size() - rawLimit);
        String summary = summarizeOlderMessages(olderMessages);
        if (!summary.isBlank()) {
            messages.add(new SystemMessage(summary));
        }
        List<ChatHistory> recentMessages = history.subList(history.size() - rawLimit, history.size());

        messages.addAll(recentMessages.stream().map(h -> {
            switch (h.getMessageType()) {
                case "USER": return new UserMessage(h.getContent());
                case "SYSTEM": return new SystemMessage(h.getContent());
                default: return new AssistantMessage(h.getContent());
            }
        }).collect(Collectors.toList()));

        return messages;
    }

    private String summarizeOlderMessages(List<ChatHistory> olderMessages) {
        StringJoiner joiner = new StringJoiner(" | ");
        int length = 0;

        for (ChatHistory message : olderMessages) {
            String prefix = switch (message.getMessageType()) {
                case "USER" -> "User";
                case "SYSTEM" -> "System";
                default -> "Assistant";
            };
            String content = message.getContent().replaceAll("\\s+", " ").trim();
            if (content.length() > 120) {
                content = content.substring(0, 117).trim() + "...";
            }

            String snippet = prefix + ": " + content;
            if (length + snippet.length() > MAX_SUMMARY_CHARS) {
                break;
            }
            joiner.add(snippet);
            length += snippet.length();
        }

        String summary = joiner.toString();
        if (summary.isBlank()) {
            return "Previous conversation context is available.";
        }
        return "Summary of earlier conversation: " + summary;
    }

    @Override
    @Transactional
    public void clear(String conversationId) {
        log.debug("Clearing chat memory for conversation: {}", conversationId);
        repository.deleteByConversationId(conversationId);
    }
}