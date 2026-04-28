package com.shebaledger.core.chatbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionService.class);
    private final VectorStore vectorStore;

    @Value("classpath:docs/VSLA_Manual_Ethiopia.pdf")
    private Resource vslaManual;

    public KnowledgeIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * This method runs once when the server starts. 
     * In a production environment, you would trigger this via an Admin API.
     */
    public void ingestProjectDocs() {
        try {
            log.info("Starting Knowledge Ingestion for Sheba Ledger...");

            // 1. Read the PDF document
            PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(vslaManual);
            List<Document> rawDocuments = pdfReader.get();

            // 2. Transform: Split the large document into smaller chunks 
            // This ensures the AI can find specific rules without getting "confused" by irrelevant text.
            TokenTextSplitter splitter = new TokenTextSplitter(
                    800, // Chunk size (tokens)
                    200, // Minimum chunk size
                    50,  // Overlap to keep context between chunks
                    100, // Max chunks per document
                    true // Keep separators
            );

            List<Document> chunks = splitter.apply(rawDocuments);

            // 3. Enrich: Add metadata so the AI knows where the info came from
            chunks.forEach(doc -> doc.getMetadata().put("source", "VSLA_Ethiopia_Manual_2025"));

            // 4. Load: Generate embeddings using 'nomic-embed-text' and save to PostgreSQL
            vectorStore.add(chunks);

            log.info("Successfully ingested {} chunks into the Vector Store.", chunks.size());

        } catch (Exception e) {
            log.error("Failed to ingest documentation: ", e);
        }
    }
}
