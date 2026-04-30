package com.shebaledger.core.chatbot.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.InMemoryChatMemory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatbotConfig {

    // DELTA: Using InMemoryChatMemory for Spring AI 1.0.0-M4 compatibility
    // NOTE: Chat history is retained for the server lifetime
    // For persistent storage across restarts, implement a custom ChatMemory backed by the chat_history table
    @Bean
    public ChatMemory chatMemory() {
        return new InMemoryChatMemory();
    }

    // DELTA: Registered advisors and functions at the ChatClient bean level for centralized management
    @Bean
    public ChatClient shebaChatClient(ChatClient.Builder builder,
                                      ChatMemory chatMemory,
                                      VectorStore vectorStore) {
        return builder
                .defaultSystem("You are ShebaBot, a financial assistant for Sheba Ledger VSLA groups. " +
                               "Always use your functions to fetch real-time financial data before answering member questions. " +
                               "Respond with empathy and in the member's preferred language.")
                // 1. Enable Chat Memory with dynamic conversation ID injection at runtime
                .defaultAdvisors(new MessageChatMemoryAdvisor(chatMemory))
                // 2. Enable RAG Pipeline: Grounds LLM in VSLA manuals, SRS, and SDS documents
                .defaultAdvisors(new QuestionAnswerAdvisor(vectorStore, SearchRequest.defaults().withTopK(3)))
                // 3. Register custom financial functions so LLM can call them for real-time data
                .defaultFunctions("getMemberBalance", "getLoanStatus", "getCreditScoreExplanation")
                .build();
    }
}