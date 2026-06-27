package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sync_records")
@Getter
@Setter
@Builder
@AllArgsConstructor
public class SyncRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID syncId;

    @Column(nullable = false, length = 40)
    private String triggerType; // MANUAL | AUTO | DEVICE_PUSH | SCHEDULED

    @Column(nullable = false)
    private Instant startedAt;

    private Instant completedAt;
    private Long durationMs;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus status = SyncStatus.IN_PROGRESS;

    private Integer recordsSent;
    private Integer recordsReceived;
    private Integer conflictsDetected;
    private Integer errorsEncountered;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private VSLAGroup vslaGroup;

    @Column(length = 2000)
    private String errorDetail;

    @Column(length = 100)
    private String initiatorDevice;

    @CreationTimestamp
    private Instant createdAt;

    /** Preserve the status default for JPA / {@code new SyncRecord()} (see Loan for rationale). */
    public SyncRecord() {
        this.status = SyncStatus.IN_PROGRESS;
    }

    public enum SyncStatus {
        IN_PROGRESS, COMPLETED, FAILED, PARTIAL;
    }
}
