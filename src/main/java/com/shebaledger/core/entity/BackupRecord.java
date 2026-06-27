package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "backup_records")
@Getter
@Setter
@Builder
@AllArgsConstructor
public class BackupRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID backupId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupType type;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant completedAt;
    private Long durationMs;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupStatus status = BackupStatus.IN_PROGRESS;

    private Long sizeBytes;

    @Column(length = 500)
    private String storageLocation;

    @Column(length = 200)
    private String label;

    @Column(length = 2000)
    private String errorDetail;

    @Column(length = 64)
    private String checksum;

    @CreationTimestamp
    private Instant createdAt;

    /** Preserve the status default for JPA / {@code new BackupRecord()} (see Loan for rationale). */
    public BackupRecord() {
        this.status = BackupStatus.IN_PROGRESS;
    }

    public enum BackupType {
        MANUAL, AUTOMATIC;
    }

    public enum BackupStatus {
        IN_PROGRESS, COMPLETED, FAILED, RESTORING, RESTORED;
    }
}
