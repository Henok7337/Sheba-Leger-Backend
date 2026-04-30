package com.shebaledger.core.entity;

import jakarta.persistence.*;
import jakarta.persistence.Index;
import lombok.*;
import java.time.LocalDateTime;

/**
 * ChatHistory: Represents a single message in a member's conversation with ShebaBot.
 * This entity persists chat exchanges to the PostgreSQL database, ensuring
 * conversation context survives server restarts.
 */
@Entity
@Table(name = "chat_history", indexes = @Index(name = "idx_chat_history_conversation_id", columnList = "conversation_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatHistory {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "conversation_id", nullable = false)
    private String conversationId; // Maps to memberId for per-user sessions

    @Column(name = "message_type", nullable = false)
    private String messageType; // "USER", "ASSISTANT", "SYSTEM"

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
