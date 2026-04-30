package com.shebaledger.core.repository;

import com.shebaledger.core.entity.ChatHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
     * Delete all messages for a specific conversation.
     * Used when clearing chat memory for a member.
     */
    void deleteByConversationId(String conversationId);
}