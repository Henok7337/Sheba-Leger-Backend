package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_send_records")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SmsSendRecord {
    public enum SmsSendStatus {
        IN_PROGRESS,
        SENT,
        FAILED,
        DISABLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String actorId;

    private UUID templateId;

    @Column(length = 100)
    private String templateName;

    @Column(length = 40)
    private String templateType;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SmsSendStatus status = SmsSendStatus.IN_PROGRESS;

    @Column(nullable = false)
    private Integer recipientCount;

    @Lob
    private String recipientNumbersJson;

    @Lob
    private String templateVariablesJson;

    @Lob
    private String requestSnapshotJson;

    @Lob
    private String renderedMessage;

    @Lob
    private String providerResponse;

    @Column(length = 2000)
    private String errorDetail;

    @Builder.Default
    @Column(nullable = false, length = 40)
    private String provider = "AFRICAS_TALKING";

    @Column(nullable = false)
    private Instant startedAt;

    private Instant completedAt;

    @CreationTimestamp
    private Instant createdAt;
}

