package com.shebaledger.core.chatbot.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Slf4j
@Service
public class ShebaChatService {

    private final ChatClient chatClient;

    public ShebaChatService(ChatClient.Builder builder, ChatMemory chatMemory, VectorStore vectorStore) {
        // Configure the unified ChatClient with RAG and Memory Advisors
        this.chatClient = builder
                .defaultSystem("You are ShebaBot, an intelligent and empathetic financial assistant for VSLA members. " +
                               "Always respond in the user's requested language. Keep answers concise and helpful.")
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory),
                        new QuestionAnswerAdvisor(vectorStore)
                )
                .build();
    }

    public String chat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(a -> a.param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, userId))
                .call()
                .content();
    }

    public Flux<String> streamChat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(a -> a.param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, userId))
                .stream()
                .content();
    }
}
