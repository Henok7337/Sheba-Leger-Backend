package com.shebaledger.core.chatbot.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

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

    // Centralized template - defines the "Persona" once
    private static final String SYSTEM_PROMPT_TEMPLATE = """
        You are ShebaBot, a helpful financial assistant for VSLA members.
        Your primary goal is to assist with balance inquiries and loan status.
        IMPORTANT: You must respond entirely in {language}.
        Keep answers concise and culturally respectful. Always be honest about limitations.
        """;

    public ShebaChatService(ChatClient.Builder builder,
                            ChatMemory chatMemory,
                            VectorStore vectorStore) {

        // Final Configuration: Glues Memory, RAG, and Functions together
        this.chatClient = builder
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
     * Security: userId is injected into prompt context so tools know which member to query.
     * Tools still verify access via SecurityContextHolder to prevent hijacking.
     * 
     * @param chatId The authenticated Member ID from the JWT token.
     * @param userMessage Query in Amharic, Oromo, Tigrinya, or English.
     * @param userLang The user's preferred language (e.g., "Amharic", "English").
     * @return Localized AI response synthesized from DB state, vector knowledge base, and VSLA rules.
     */
    public String chat(String chatId, String userMessage, String userLang) {
        log.debug("Processing chat request for member: {}", chatId);
        
        try {
            String response = this.chatClient.prompt()
                    .user(userMessage)
                    // Dynamic system prompt with language specification
                    .system(s -> s.text(SYSTEM_PROMPT_TEMPLATE)
                                  .param("language", userLang))
                    // SECURITY & LOGIC FIX: Inject userId into prompt context
                    // so LLM knows which member to query without hallucinating
                    .system(s -> s.text("The authenticated member ID for this session is: {memberId}. " +
                                       "Use this ID when calling financial query functions.")
                                  .param("memberId", chatId))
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

    /**
     * Streams the AI response as Server-Sent Events (SSE) for real-time typing effect.
     * 
     * Each chunk is emitted individually as the LLM generates tokens. This dramatically
     * improves perceived performance for local models like Qwen 2.5 that need 5-20 seconds
     * to generate a full response.
     * 
     * @param chatId The authenticated Member ID from the JWT token.
     * @param userMessage Query in Amharic, Oromo, Tigrinya, or English.
     * @param userLang The user's preferred language (e.g., "Amharic", "English").
     * @return Flux<String> emitting response chunks as SSE events
     */
    public Flux<String> streamChat(String chatId, String userMessage, String userLang) {
        log.debug("Processing streaming chat request for member: {}", chatId);
        
        try {
            return this.chatClient.prompt()
                    .user(userMessage)
                    // Dynamic system prompt with language specification
                    .system(s -> s.text(SYSTEM_PROMPT_TEMPLATE)
                                  .param("language", userLang))
                    // SECURITY & LOGIC FIX: Inject userId into prompt context
                    .system(s -> s.text("The authenticated member ID for this session is: {memberId}. " +
                                       "Use this ID when calling financial query functions.")
                                  .param("memberId", chatId))
                    // Memory and context parameters for the conversation
                    .advisors(a -> a
                            .param(CHAT_MEMORY_CONVERSATION_ID_KEY, chatId)
                            .param(CHAT_MEMORY_RETRIEVAL_SIZE_KEY, 10))
                    .stream()
                    .content()
                    .doOnError(e -> log.error("Error in streaming chat for member {}: ", chatId, e))
                    .onErrorResume(e -> Flux.just("I apologize, but I encountered an error processing your request. Please try again later."));
            
        } catch (Exception e) {
            log.error("Error initializing streaming chat for member {}: ", chatId, e);
            return Flux.just("I apologize, but I encountered an error processing your request. Please try again later.");
        }
    }
}
