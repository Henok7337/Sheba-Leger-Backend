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
    private final VectorStore vectorStore;
    private final ChatMemory chatMemory;

    public ShebaChatService(ChatClient chatClient, VectorStore vectorStore, ChatMemory chatMemory) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.chatMemory = chatMemory;
    }

    public String chat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(new MessageChatMemoryAdvisor(chatMemory, userId, 10), new QuestionAnswerAdvisor(vectorStore))
                .call()
                .content();
    }

    public Flux<String> streamChat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(new MessageChatMemoryAdvisor(chatMemory, userId, 10), new QuestionAnswerAdvisor(vectorStore))
                .stream()
                .content();
    }
}
