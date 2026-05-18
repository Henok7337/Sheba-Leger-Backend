package com.shebaledger.core.chatbot.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * KnowledgeIngestionService: Implements the RAG Document Ingestion Pipeline.
 * It scans the docs folder, chunks PDFs (SRS, SDS, Manuals), generates embeddings,
 * and saves them to the PostgreSQL Vector Store.
 * 
 * OPTIMIZATION: Added idempotency check to prevent duplicate embeddings on every startup.
 */
@Service
@ConditionalOnProperty(prefix = "spring.ai.vectorstore", name = "enabled", havingValue = "true", matchIfMissing = false)
public class KnowledgeIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionService.class);
    private static final long INGESTION_LOCK_KEY = 912345678L;

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    public KnowledgeIngestionService(VectorStore vectorStore, JdbcTemplate jdbcTemplate) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Checks if the vector store has already been populated.
     * @return true if documents have already been ingested
     */
    private boolean isVectorStorePopulated() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM vector_store LIMIT 1",
                Integer.class
            );
            return count != null && count > 0;
        } catch (Exception e) {
            // If table doesn't exist or query fails, assume not populated
            log.debug("Vector store population check failed (may not exist yet): ", e);
            return false;
        }
    }

    /**
     * Scans classpath:docs/ for all PDF files and ingests them.
     * This fulfills the requirement for the AI to have "Static Knowledge" 
     * of the SRS, SDS, and VSLA rules.
     * 
     * IDEMPOTENCY: If vectors already exist, skips ingestion to avoid duplicates.
     * ASYNC: Runs in background to prevent blocking HTTP threads during large PDF processing.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Async
    public void ingest() {
        if (!acquireIngestionLock()) {
            log.info("Another instance is already running knowledge ingestion. Skipping startup ingestion.");
            return;
        }

        try {
            // IDEMPOTENCY CHECK: Prevent duplicate embeddings on every startup
            if (isVectorStorePopulated()) {
                log.info("Vector store already populated. Skipping ingestion.");
                return;
            }

            log.info("--- STARTING MULTI-DOCUMENT KNOWLEDGE INGESTION FOR SHEBA LEDGER ---");

            // 1. Locate all PDF files in the resources/docs folder
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:docs/*.pdf");

            if (resources.length == 0) {
                log.warn("No documentation PDFs found in src/main/resources/docs/");
                return;
            }

            for (Resource pdfResource : resources) {
                log.info("Processing document: {}", pdfResource.getFilename());

                // 2. Read: Extract text from PDF
                PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(pdfResource);
                List<Document> rawDocuments = pdfReader.get();

                // 3. Transform: Chunking (800 token size with 50 token overlap)
                // This ensures the AI can pinpoint specific rules in the SDS/SRS.
                TokenTextSplitter splitter = new TokenTextSplitter(800, 50, 0, 100, true);
                List<Document> chunks = splitter.apply(rawDocuments);

                // 4. Enrich: Tag chunks with their filename so the AI knows the source
                chunks.forEach(doc -> doc.getMetadata().put("source_file", pdfResource.getFilename()));

                // 5. Load: Save to Vector Store (nomic-embed-text generates the math)
                vectorStore.add(chunks);
                
                log.info("Successfully ingested {} chunks from {}", chunks.size(), pdfResource.getFilename());
            }

            log.info("--- TOTAL KNOWLEDGE BASE UPDATE COMPLETE ---");

        } catch (Exception e) {
            log.error("Failed to execute knowledge ingestion pipeline: ", e);
        } finally {
            releaseIngestionLock();
        }
    }

    private boolean acquireIngestionLock() {
        try {
            Boolean acquired = jdbcTemplate.queryForObject(
                    "SELECT pg_try_advisory_lock(?)",
                    Boolean.class,
                    INGESTION_LOCK_KEY
            );
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            log.warn("Unable to acquire ingestion advisory lock; proceeding cautiously: {}", e.getMessage());
            return false;
        }
    }

    private void releaseIngestionLock() {
        try {
            Boolean released = jdbcTemplate.queryForObject(
                    "SELECT pg_advisory_unlock(?)",
                    Boolean.class,
                    INGESTION_LOCK_KEY
            );
            if (!Boolean.TRUE.equals(released)) {
                log.warn("Failed to release ingestion advisory lock or lock was not held by this session.");
            }
        } catch (Exception ex) {
            log.warn("Unable to release ingestion advisory lock cleanly: {}", ex.getMessage());
        }
    }
}
