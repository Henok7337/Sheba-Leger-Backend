package com.shebaledger.core.chatbot.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVAL_SIZE_KEY;

@Service
public class ShebaChatService {

    private final ChatClient chatClient;

    public ShebaChatService(ChatClient.Builder builder, 
                            ChatMemory chatMemory,
                            @Value("${sheba.ai.system-prompt}") String systemPrompt) {
        
        // We configure the ChatClient with a Memory Advisor.
        // This ensures the bot remembers the last 10 messages for each user.
        this.chatClient = builder
                .defaultSystem(systemPrompt)
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory)
                )
                .build();
    }

    /**
     * Processes the chat request.
     * @param chatId A unique ID for the conversation (usually the Member ID or Session ID)
     * @param userMessage The message from the user in Amharic, Oromo, Tigrinya, or English.
     * @return The AI's response.
     */
    public String chat(String chatId, String userMessage) {
        return this.chatClient.prompt()
                .user(userMessage)
                .advisors(a -> a
                        .param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVAL_SIZE_KEY, 10))
                .call()
                .content();
    }
}
