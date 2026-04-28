package com.shebaledger.core.chatbot.config;

import com.shebaledger.core.chatbot.service.KnowledgeIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ChatbotInitializer ensures that the AI's "Static Knowledge" (Step 3) 
 * is synchronized with the PostgreSQL Vector Store on application startup.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class ChatbotInitializer {

    private final KnowledgeIngestionService ingestionService;

    @Bean
    CommandLineRunner initializeAiKnowledge() {
        return args -> {
            log.info("--- AI BOOTSTRAP STARTING ---");
            
            // This triggers the Step 3 Ingestion Pipeline:
            // 1. Reads the PDF manual from resources.
            // 2. Chunks it using TokenTextSplitter.
            // 3. Generates embeddings via Ollama.
            // 4. Saves to the 'vector_store' table created in Step 1.
            try {
                ingestionService.ingestProjectDocs();
                log.info("--- AI KNOWLEDGE BASE READY ---");
            } catch (Exception e) {
                log.error("--- AI INITIALIZATION FAILED: {} ---", e.getMessage());
            }
        };
    }
}
