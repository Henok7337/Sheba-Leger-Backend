package com.shebaledger.core.chatbot.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test") // Uses application-test.yml
class ShebaChatServiceTest {

    @Autowired
    private ShebaChatService shebaChatService;

    // Mocking the vector store to avoid needing Postgres pgvector running during pure unit tests
    @MockBean
    private VectorStore vectorStore;

    @MockBean
    private ChatClient chatClient;

    @Test
    void contextLoadsAndServiceIsInitialized() {
        // DELTA: Ensures the chatbot module wires correctly without throwing UnsatisfiedDependencyException
        assertThat(shebaChatService).isNotNull();
    }
}