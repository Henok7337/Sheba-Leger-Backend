package com.shebaledger.core.chatbot.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "spring.ai.vectorstore", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoOpVectorStoreConfiguration {

    @Bean
    @ConditionalOnMissingBean(VectorStore.class)
    public VectorStore noOpVectorStore() {
        return new VectorStore() {

            @Override
            public void add(List<Document> documents) {
                // No-op: vector store is disabled in the active profile.
            }

            @Override
            public Optional<Boolean> delete(List<String> ids) {
                // No-op: vector store is disabled in the active profile.
                return Optional.of(false);
            }

            @Override
            public List<Document> similaritySearch(SearchRequest request) {
                return Collections.emptyList();
            }
        };
    }
}
