package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_log_seq")
    @SequenceGenerator(name = "audit_log_seq", sequenceName = "audit_log_seq", allocationSize = 1)
    private Long logId;

    @Column(nullable = false, length = 200)
    private String actorId;

    @Column(length = 200)
    private String actorName;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(nullable = false, length = 100)
    private String entityType;

    private UUID entityId;

    @Column(columnDefinition = "jsonb")
    private String preValue;

    @Column(columnDefinition = "jsonb")
    private String postValue;

    @Column(length = 64)
    private String checksum;

    @Column(length = 50)
    private String ipAddress;

    @Column(length = 100)
    private String deviceId;

    @Column(nullable = false)
    private Instant eventTimestamp;

    @CreationTimestamp
    private Instant createdAt;
}
