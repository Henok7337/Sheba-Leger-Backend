package com.shebaledger.core.chatbot.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVAL_SIZE_KEY;

/**
 * ShebaChatService: The central orchestration point for the Localized AI.
 * This service implements a Hybrid RAG + Agentic architecture:
 * 1. RAG: Searches VSLA Manuals in the PostgreSQL Vector Store.
 * 2. Agentic: Calls Java functions to check real-time financial balances.
 * 3. Localized: Operates via Qwen 2.5/Llama 3.1 in Ethiopian languages.
 */
@Service
public class ShebaChatService {

    private final ChatClient chatClient;

    public ShebaChatService(ChatClient.Builder builder, 
                            ChatMemory chatMemory,
                            VectorStore vectorStore,
                            @Value("${sheba.ai.system-prompt}") String systemPrompt) {
        
        // Final Configuration: Glues Memory, RAG, and Functions together
        this.chatClient = builder
                .defaultSystem(systemPrompt)
                // Register Tool beans (from MemberFinancialFunctions.java)
                .defaultFunctions("getMemberBalance", "getLoanStatus", "getCreditScoreExplanation")
                .defaultAdvisors(
                        // Advisor 1: Maintains conversation history context
                        new MessageChatMemoryAdvisor(chatMemory),
                        // Advisor 2: Performs vector search on documentation before answering
                        new QuestionAnswerAdvisor(vectorStore)
                )
                .build();
    }

    /**
     * Processes the conversational request.
     * * @param chatId The authenticated Member ID from the JWT token.
     * @param userMessage Query in Amharic, Oromo, Tigrinya, or English.
     * @return Localized AI response synthesized from DB state and VSLA rules.
     */
    public String chat(String chatId, String userMessage) {
        return this.chatClient.prompt()
                .user(userMessage)
                // Secure Context Injection: Prevents ID spoofing in function calls
                .system(s -> s.param("memberId", chatId))
                .advisors(a -> a
                        .param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                        .param(CHAT_MEMORY_RETRIEVAL_SIZE_KEY, 10))
                .call()
                .content();
    }
}
