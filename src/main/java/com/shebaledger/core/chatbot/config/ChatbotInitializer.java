package com.shebaledger.core.chatbot.config;

import com.shebaledger.core.chatbot.service.KnowledgeIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * ChatbotInitializer ensures that the AI's "Static Knowledge" (VSLA Manuals, SRS, SDS)
 * is synchronized with the PostgreSQL Vector Store on application startup.
 * 
 * OPTIMIZATION: Added idempotency check to prevent duplicate embedding generation
 * on every restart. This is critical when using local Ollama instances.
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "spring.ai.vectorstore", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class ChatbotInitializer {

    private final KnowledgeIngestionService ingestionService;
    private final JdbcTemplate jdbcTemplate;

    @Bean
    CommandLineRunner initializeAiKnowledge() {
        return args -> {
            log.info("--- AI BOOTSTRAP STARTING ---");
            
            // OPTIMIZATION: Prevent duplicate embedding generation on every restart
            // Querying for existing vectors saves expensive compute cycles with local Ollama
            try {
                // First, check if the vector_store table exists to avoid SQL errors
                boolean tableExists = jdbcTemplate.queryForList(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'vector_store'"
                ).size() > 0;
                
                if (tableExists) {
                    Integer docCount = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM vector_store", 
                        Integer.class
                    );
                    
                    if (docCount != null && docCount > 0) {
                        log.info("--- AI KNOWLEDGE BASE ALREADY POPULATED ({} records). SKIPPING INGESTION. ---", docCount);
                        return;
                    }
                } else {
                    log.warn("Vector store table does not exist. Proceeding with ingestion.");
                }
            } catch (DataAccessException e) {
                // FIXED: Catch SQL exceptions if vector_store table is missing
                log.warn("Vector store table not found or empty. Proceeding with ingestion.");
            }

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
