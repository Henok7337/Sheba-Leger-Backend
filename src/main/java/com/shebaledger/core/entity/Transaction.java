package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
@Getter
@Setter
@Builder
@AllArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private VSLAGroup group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meeting_id", foreignKey = @ForeignKey(name = "fk_transactions_meeting"))
    private Meeting meeting;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus syncStatus = SyncStatus.PENDING;

    @Column(length = 64)
    private String checksum;

    @Builder.Default
    @Column(nullable = false)
    private Instant transactionTimestamp = Instant.now();

    @Column(length = 100)
    private String originDevice;

    @CreationTimestamp
    private Instant createdAt;

    /**
     * JPA and direct {@code new Transaction()} construction apply the same defaults the builder
     * applies via {@code @Builder.Default} (Lombok does not populate those in a generated no-args
     * constructor).
     */
    public Transaction() {
        this.syncStatus = SyncStatus.PENDING;
        this.transactionTimestamp = Instant.now();
    }

    /** Convenience accessor for the associated meeting id (null when unlinked). */
    public UUID getMeetingId() {
        return meeting != null ? meeting.getId() : null;
    }

    public enum TransactionType {
        SAVING, REPAYMENT, WITHDRAWAL, FINE, SHARE_OUT, DEPOSIT;
    }

    public enum SyncStatus {
        PENDING, SYNCED, FAILED, CONFLICT;
    }
}
