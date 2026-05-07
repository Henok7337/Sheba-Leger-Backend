package com.shebaledger.test.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.chat.client.ChatClient;
import org.mockito.Mockito;

@Configuration
public class ChatbotTestConfig {

    @Bean
    public VectorStore vectorStore() {
        return Mockito.mock(VectorStore.class);
    }

    @Bean
    public ChatClient.Builder chatClientBuilder() {
        // Use RETURNS_DEEP_STUBS so that chained method calls work without explicit configuration
        return Mockito.mock(ChatClient.Builder.class, Mockito.RETURNS_DEEP_STUBS);
    }
}
