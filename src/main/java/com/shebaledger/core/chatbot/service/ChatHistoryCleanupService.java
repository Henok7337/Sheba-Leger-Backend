package com.shebaledger.core.chatbot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.shebaledger.core.repository.ChatHistoryRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ChatHistoryCleanupService: Scheduled task to prune old chat history and embedded documents.
 * 
 * This prevents the database from becoming bloated with stale conversation data
 * and unused vector embeddings over time.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatHistoryCleanupService {

    private final ChatHistoryRepository chatHistoryRepository;
    private final JdbcTemplate jdbcTemplate;

    @Value("${chatbot.history.retention-days:30}")
    private int retentionDays;

    /**
     * Prune chat history older than the configured retention period.
     * Runs daily at 03:30 UTC by default.
     * 
     * Can be disabled via: chatbot.history.cleanup-enabled=false
     */
    @Scheduled(cron = "${chatbot.history.cleanup-cron:0 30 3 * * *}")
    @Transactional
    public void cleanupOldChatHistory() {
        log.info("[SCHEDULER] Chat history cleanup starting (retention: {} days)", retentionDays);
        try {
            Instant cutoffDate = Instant.now().minus(retentionDays, ChronoUnit.DAYS);

            // Prune stale vector entries that are tied to conversations with no recent activity.
            List<String> staleConversationIds = jdbcTemplate.queryForList(
                    "SELECT conversation_id FROM chat_history GROUP BY conversation_id HAVING MAX(created_at) < ?",
                    String.class, cutoffDate);
            int prunedVectors = 0;
            if (!staleConversationIds.isEmpty()) {
                prunedVectors = deleteVectorStoreBatches(staleConversationIds, 100);
            }

            // Delete chat history older than the cutoff date
            long deletedCount = chatHistoryRepository.deleteByCreatedAtBefore(cutoffDate);
            log.info("[SCHEDULER] Deleted {} chat history entries older than {} and pruned {} vector_store entries", deletedCount, cutoffDate, prunedVectors);
        } catch (Exception e) {
            log.error("[SCHEDULER] Chat history cleanup failed: {}", e.getMessage(), e);
        }
    }

    private int deleteVectorStoreBatches(List<String> conversationIds, int batchSize) {
        int totalDeleted = 0;
        for (int i = 0; i < conversationIds.size(); i += batchSize) {
            int end = Math.min(i + batchSize, conversationIds.size());
            List<String> batch = conversationIds.subList(i, end);
            String placeholders = batch.stream().map(id -> "?").collect(Collectors.joining(","));
            String sql = "DELETE FROM vector_store WHERE metadata->>'conversation_id' IN (" + placeholders + ")";
            totalDeleted += jdbcTemplate.update(sql, batch.toArray());
        }
        return totalDeleted;
    }
}
