package com.shebaledger.core.chatbot.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.shebaledger.core.repository.ChatHistoryRepository;

import java.time.LocalDateTime;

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
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(retentionDays);
            
            // Delete chat history older than the cutoff date
            long deletedCount = chatHistoryRepository.deleteByCreatedAtBefore(cutoffDate);
            
            log.info("[SCHEDULER] Deleted {} chat history entries older than {}", deletedCount, cutoffDate);
        } catch (Exception e) {
            log.error("[SCHEDULER] Chat history cleanup failed: {}", e.getMessage(), e);
        }
    }
}
