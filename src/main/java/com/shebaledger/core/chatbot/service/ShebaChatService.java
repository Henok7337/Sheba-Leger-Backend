package com.shebaledger.core.chatbot.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVAL_SIZE_KEY;

@Service
public class ShebaChatService {

    private final ChatClient chatClient;

    public ShebaChatService(ChatClient.Builder builder, 
                            ChatMemory chatMemory,
                            @Value("${sheba.ai.system-prompt}") String systemPrompt) {
        
        // Configuration with Memory and Function Calling registration
        this.chatClient = builder
                .defaultSystem(systemPrompt)
                // Register the Tool beans defined in MemberFinancialFunctions
                .defaultFunctions("getMemberBalance", "getLoanStatus") 
                .defaultAdvisors(
                        new MessageChatMemoryAdvisor(chatMemory)
                )
                .build();
    }

    /**
     * Processes the chat request.
     * The AI now uses localized Llama 3.1 logic to decide if it needs to call
     * the financial tools based on the user's intent.
     * * @param chatId The unique Member ID from the JWT
     * @param userMessage Message in Amharic, Oromo, Tigrinya, or English
     */
    public String chat(String chatId, String userMessage) {
        return this.chatClient.prompt()
                .user(userMessage)
                // Pass the memberId into the AI context so the functions can access it
                .system(s -> s.param("memberId", chatId))
                .advisors(a -> a
                        .param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVAL_SIZE_KEY, 10))
                .call()
                .content();
    }
}
