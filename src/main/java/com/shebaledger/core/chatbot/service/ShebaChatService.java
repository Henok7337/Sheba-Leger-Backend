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

    public ShebaChatService(ChatClient chatClient, VectorStore vectorStore) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
    }

    public String chat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(a -> a.param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, userId),
                          new QuestionAnswerAdvisor(vectorStore))
                .call()
                .content();
    }

    public Flux<String> streamChat(String userId, String message, String language) {
        return chatClient.prompt()
                .system(s -> s.param("language", language))
                .user(message)
                .advisors(a -> a.param(MessageChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY, userId),
                          new QuestionAnswerAdvisor(vectorStore))
                .stream()
                .content();
    }
}
