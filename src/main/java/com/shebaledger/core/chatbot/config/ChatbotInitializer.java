package com.shebaledger.core.chatbot.config;

import com.shebaledger.core.chatbot.service.KnowledgeIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "spring.ai.vectorstore", name = "enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class ChatbotInitializer {

    private final KnowledgeIngestionService ingestionService;

    @Bean
    CommandLineRunner initializeAiKnowledge() {
        return args -> {
            log.info("--- AI BOOTSTRAP STARTING ---");
            try {
                log.info("--- INGESTING DOCUMENTS INTO PGVECTOR ---");
                ingestionService.ingest();
                log.info("--- AI KNOWLEDGE BASE READY ---");
            } catch (Exception e) {
                log.error("--- AI INITIALIZATION FAILED: {} ---", e.getMessage(), e);
                log.warn("Chatbot will start without populated vector knowledge. Use the /api/v1/chatbot/admin/ingest endpoint to recover without restarting.");
            }
        };
    }
}
