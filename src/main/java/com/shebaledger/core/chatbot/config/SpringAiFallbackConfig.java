package com.shebaledger.core.chatbot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.DefaultChatClientBuilder;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.PgVectorStore;
import org.springframework.ai.vectorstore.PgVectorStore.PgDistanceType;
import org.springframework.ai.vectorstore.PgVectorStore.PgIndexType;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import reactor.core.publisher.Flux;

import java.nio.charset.Charset;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Configuration(proxyBeanMethods = false)
public class SpringAiFallbackConfig {

    private static final Logger log = LoggerFactory.getLogger(SpringAiFallbackConfig.class);

    @Bean
    @ConditionalOnProperty(prefix = "spring.ai.vectorstore", name = "enabled", havingValue = "true", matchIfMissing = false)
    @ConditionalOnMissingBean(VectorStore.class)
    public VectorStore pgVectorStore(JdbcTemplate jdbcTemplate,
                                     EmbeddingModel embeddingModel,
                                     Environment env) {
        int dimensions = env.getProperty("spring.ai.vectorstore.pgvector.dimensions", Integer.class, 768);
        PgDistanceType distanceType = safeEnum(env.getProperty("spring.ai.vectorstore.pgvector.distance-type"), PgDistanceType.COSINE_DISTANCE);
        PgIndexType indexType = safeEnum(env.getProperty("spring.ai.vectorstore.pgvector.index-type"), PgIndexType.HNSW);
        boolean initializeSchema = env.getProperty("spring.ai.vectorstore.pgvector.initialize-schema", Boolean.class, true);

        String actualUrl = null;
        if (jdbcTemplate.getDataSource() != null) {
            try (Connection conn = jdbcTemplate.getDataSource().getConnection()) {
                actualUrl = conn.getMetaData().getURL();
            } catch (SQLException ex) {
                log.warn("Unable to detect actual JDBC URL from DataSource; assuming fallback mode.", ex);
            }
        }

        if (actualUrl == null || !actualUrl.startsWith("jdbc:postgresql:")) {
            log.warn("Vector store requires PostgreSQL, but the active datasource is not PostgreSQL ({}). Using no-op VectorStore.", actualUrl);
            return new NoOpVectorStore();
        }

        try {
            log.info("Creating PgVectorStore with dimensions={}, distanceType={}, indexType={}, initializeSchema={}",
                    dimensions, distanceType, indexType, initializeSchema);
            return new PgVectorStore(jdbcTemplate, embeddingModel, dimensions, distanceType, true, indexType, initializeSchema);
        } catch (Exception ex) {
            log.warn("Unable to create PgVectorStore; falling back to no-op VectorStore. Check your PostgreSQL/pgvector setup.", ex);
            return new NoOpVectorStore();
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
    @ConditionalOnMissingBean(EmbeddingModel.class)
    public EmbeddingModel fallbackEmbeddingModel(Environment env) {
        int dimensions = env.getProperty("spring.ai.vectorstore.pgvector.dimensions", Integer.class, 768);
        log.warn("No EmbeddingModel bean found. Registering fallback embedding model with {} dimensions.", dimensions);
        return new FallbackEmbeddingModel(dimensions);
    }

    @Bean
    @ConditionalOnProperty(prefix = "spring.ai", name = "enabled", havingValue = "true", matchIfMissing = false)
    @ConditionalOnMissingBean(ChatClient.Builder.class)
    public ChatClient.Builder fallbackChatClientBuilder() {
        log.warn("No ChatClient.Builder bean found. Registering fallback chat client builder.");
        return ChatClient.builder(new FallbackChatModel());
    }

    private static <T extends Enum<T>> T safeEnum(String value, T defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(defaultValue.getDeclaringClass(), value.trim());
        } catch (Exception ex) {
            log.warn("Invalid enum value '{}' for {}. Using default {}.", value, defaultValue.getDeclaringClass().getSimpleName(), defaultValue);
            return defaultValue;
        }
    }

    private static final class FallbackEmbeddingModel implements EmbeddingModel {

        private final int dimensions;

        private FallbackEmbeddingModel(int dimensions) {
            this.dimensions = dimensions;
        }

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            List<String> inputs = request.getInstructions();
            if (inputs == null) {
                inputs = Collections.emptyList();
            }
            List<Embedding> embeddings = new ArrayList<>();
            for (int index = 0; index < inputs.size(); index++) {
                embeddings.add(new Embedding(new float[this.dimensions], index));
            }
            return new EmbeddingResponse(embeddings);
        }

        @Override
        public float[] embed(Document document) {
            return new float[this.dimensions];
        }
    }

    private static final class FallbackChatModel implements ChatModel {

        @Override
        public ChatResponse call(Prompt prompt) {
            String message = "Local AI provider is not configured. Chatbot is running in fallback mode.";
            return new ChatResponse(Collections.singletonList(new Generation(new AssistantMessage(message))));
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            return Flux.just(call(prompt));
        }

        @Override
        public ChatOptions getDefaultOptions() {
            return new FallbackChatOptions();
        }
    }

    private static final class FallbackChatOptions implements ChatOptions {

        @Override
        public String getModel() {
            return "fallback";
        }

        @Override
        public Double getFrequencyPenalty() {
            return null;
        }

        @Override
        public Integer getMaxTokens() {
            return null;
        }

        @Override
        public Double getPresencePenalty() {
            return null;
        }

        @Override
        public List<String> getStopSequences() {
            return Collections.emptyList();
        }

        @Override
        public Double getTemperature() {
            return null;
        }

        @Override
        public Integer getTopK() {
            return null;
        }

        @Override
        public Double getTopP() {
            return null;
        }

        @Override
        public ChatOptions copy() {
            return this;
        }
    }

    private static final class NoOpVectorStore implements VectorStore {

        @Override
        public void add(List<Document> documents) {
            // No-op: pgvector backend unavailable.
        }

        @Override
        public Optional<Boolean> delete(List<String> ids) {
            return Optional.of(false);
        }

        @Override
        public List<Document> similaritySearch(SearchRequest request) {
            return Collections.emptyList();
        }
    }
}
