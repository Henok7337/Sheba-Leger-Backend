package com.shebaledger.core.repository;

import com.shebaledger.core.entity.ChatHistory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ChatHistoryRepository: JPA repository for managing chat message persistence.
 * Provides methods for retrieving and managing conversation history for VSLA members.
 */
@Repository
public interface ChatHistoryRepository extends JpaRepository<ChatHistory, String> {
    
    /**
     * Find all messages for a specific conversation, ordered by creation time.
     * Used by PersistentChatMemory to retrieve conversation context.
     */
    List<ChatHistory> findByConversationIdOrderByCreatedAtAsc(String conversationId);
    
    /**
     * Find the last N messages for a specific conversation, ordered by creation time descending.
     * Used by PersistentChatMemory to limit context window.
     */
    List<ChatHistory> findByConversationIdOrderByCreatedAtDesc(String conversationId, Pageable pageable);
    
    /**
     * Delete all messages for a specific conversation.
     * Used when clearing chat memory for a member.
     */
    void deleteByConversationId(String conversationId);

    /**
     * Delete chat history messages older than the specified cutoff date.
     * Used for scheduled cleanup/archival to prevent database bloat.
     * 
     * @param cutoffDate Messages created before this date will be deleted
     * @return Number of records deleted
     */
    @Modifying
    @Query("DELETE FROM ChatHistory ch WHERE ch.createdAt < :cutoffDate")
    long deleteByCreatedAtBefore(@Param("cutoffDate") LocalDateTime cutoffDate);
}