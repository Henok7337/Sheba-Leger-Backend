package com.shebaledger.core.chatbot.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVAL_SIZE_KEY;

/**
 * ShebaChatService: The central orchestration point for the Localized AI.
 * This service implements a Hybrid RAG + Agentic architecture:
 * 1. RAG: Searches VSLA Manuals in the PostgreSQL Vector Store (top-3 most relevant chunks).
 * 2. Agentic: Calls Java functions to check real-time financial balances.
 * 3. Localized: Operates via Qwen 2.5/Llama 3.1 in Ethiopian languages.
 * 4. SECURE: All tool execution uses SecurityContextHolder, preventing IDOR/prompt injection attacks.
 */
@Slf4j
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
                // Tools now securely extract memberId from SecurityContextHolder
                .defaultFunctions("getMemberBalance", "getLoanStatus", "getCreditScoreExplanation")
                .defaultAdvisors(
                        // Advisor 1: Maintains conversation history context
                        new MessageChatMemoryAdvisor(chatMemory),
                        // Advisor 2: Performs vector search on documentation before answering
                        // Uses semantic search with top-3 most relevant chunks for precision
                        new QuestionAnswerAdvisor(vectorStore, SearchRequest.defaults().withTopK(3))
                )
                .build();
    }

    /**
     * Processes the conversational request with full RAG + Agentic context.
     * 
     * Security: Tools automatically extract memberId from SecurityContextHolder,
     * preventing LLM prompt injection or IDOR attacks.
     * 
     * @param chatId The authenticated Member ID from the JWT token.
     *               This is passed to SecurityContextHolder during tool execution.
     * @param userMessage Query in Amharic, Oromo, Tigrinya, or English.
     * @return Localized AI response synthesized from DB state, vector knowledge base, and VSLA rules.
     */
    public String chat(String chatId, String userMessage) {
        log.debug("Processing chat request for member: {}", chatId);
        
        try {
            String response = this.chatClient.prompt()
                    .user(userMessage)
                    // Memory and context parameters for the conversation
                    .advisors(a -> a
                            .param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                            .param(CHAT_MEMORY_RETRIEVAL_SIZE_KEY, 10))
                    .call()
                    .content();
            
            log.debug("Chat response generated successfully for member: {}", chatId);
            return response;
            
        } catch (Exception e) {
            log.error("Error processing chat request for member {}: ", chatId, e);
            return "I apologize, but I encountered an error processing your request. Please try again later.";
        }
    }
}
