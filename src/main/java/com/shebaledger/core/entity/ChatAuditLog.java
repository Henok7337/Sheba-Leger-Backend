package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String conversationId;

    @Column(nullable = false)
    private UUID memberId;

    @Column(nullable = false, length = 100)
    private String functionName;

    @Column(columnDefinition = "jsonb")
    private String requestPayload;

    @Column(columnDefinition = "jsonb")
    private String responsePayload;

    @Column(length = 500)
    private String errorMessage;

    @CreationTimestamp
    private Instant createdAt;
}