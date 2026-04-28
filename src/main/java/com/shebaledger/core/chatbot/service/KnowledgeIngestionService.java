package com.shebaledger.core.chatbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * KnowledgeIngestionService: Implements the RAG Document Ingestion Pipeline.
 * It scans the docs folder, chunks PDFs (SRS, SDS, Manuals), generates embeddings,
 * and saves them to the PostgreSQL Vector Store.
 */
@Service
public class KnowledgeIngestionService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionService.class);
    private final VectorStore vectorStore;

    public KnowledgeIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Scans classpath:docs/ for all PDF files and ingests them.
     * This fulfills the requirement for the AI to have "Static Knowledge" 
     * of the SRS, SDS, and VSLA rules.
     */
    public void ingestProjectDocs() {
        try {
            log.info("Starting Multi-Document Knowledge Ingestion for Sheba Ledger...");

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
                TokenTextSplitter splitter = new TokenTextSplitter(800, 200, 50, 100, true);
                List<Document> chunks = splitter.apply(rawDocuments);

                // 4. Enrich: Tag chunks with their filename so the AI knows the source
                chunks.forEach(doc -> doc.getMetadata().put("source_file", pdfResource.getFilename()));

                // 5. Load: Save to Vector Store (nomic-embed-text generates the math)
                vectorStore.add(chunks);
                
                log.info("Successfully ingested {} chunks from {}", chunks.size(), pdfResource.getFilename());
            }

            log.info("Total Knowledge Base update complete.");

        } catch (Exception e) {
            log.error("Failed to execute knowledge ingestion pipeline: ", e);
        }
    }
}
