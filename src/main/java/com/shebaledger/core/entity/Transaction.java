package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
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
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus syncStatus;

    @Column(length = 64)
    private String checksum;
    @Column(nullable = false)
    private Instant transactionTimestamp;
    @Column(length = 100)
    private String originDevice;
    @CreationTimestamp
    private Instant createdAt;


    public enum TransactionType {
        SAVING, REPAYMENT, WITHDRAWAL, FINE, SHARE_OUT, DEPOSIT;
    }


    public enum SyncStatus {
        PENDING, SYNCED, FAILED, CONFLICT;
    }

    public UUID getMeetingId() {
        return meeting != null ? meeting.getId() : null;
    }

    public void setMeeting(Meeting meeting) {
        this.meeting = meeting;
    }

    public Meeting getMeeting() {
        return meeting;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static SyncStatus $default$syncStatus() {
        return SyncStatus.PENDING;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Instant $default$transactionTimestamp() {
        return Instant.now();
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class TransactionBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Member member;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private VSLAGroup group;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Meeting meeting;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal amount;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private TransactionType type;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean syncStatus$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private SyncStatus syncStatus$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String checksum;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean transactionTimestamp$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant transactionTimestamp$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String originDevice;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        TransactionBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder id(final UUID id) {
            this.id = id;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder member(final Member member) {
            this.member = member;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder group(final VSLAGroup group) {
            this.group = group;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder meeting(final Meeting meeting) {
            this.meeting = meeting;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder amount(final BigDecimal amount) {
            this.amount = amount;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder type(final TransactionType type) {
            this.type = type;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder syncStatus(final SyncStatus syncStatus) {
            this.syncStatus$value = syncStatus;
            syncStatus$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder checksum(final String checksum) {
            this.checksum = checksum;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder transactionTimestamp(final Instant transactionTimestamp) {
            this.transactionTimestamp$value = transactionTimestamp;
            transactionTimestamp$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder originDevice(final String originDevice) {
            this.originDevice = originDevice;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction.TransactionBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Transaction build() {
            SyncStatus syncStatus$value = this.syncStatus$value;
            if (!this.syncStatus$set) syncStatus$value = Transaction.$default$syncStatus();
            Instant transactionTimestamp$value = this.transactionTimestamp$value;
            if (!this.transactionTimestamp$set) transactionTimestamp$value = Transaction.$default$transactionTimestamp();
            return new Transaction(this.id, this.member, this.group, this.meeting, this.amount, this.type, syncStatus$value, this.checksum, transactionTimestamp$value, this.originDevice, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "Transaction.TransactionBuilder(id=" + this.id + ", member=" + this.member + ", group=" + this.group + ", amount=" + this.amount + ", type=" + this.type + ", syncStatus$value=" + this.syncStatus$value + ", checksum=" + this.checksum + ", transactionTimestamp$value=" + this.transactionTimestamp$value + ", originDevice=" + this.originDevice + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static Transaction.TransactionBuilder builder() {
        return new Transaction.TransactionBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Member getMember() {
        return this.member;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup getGroup() {
        return this.group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getAmount() {
        return this.amount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public TransactionType getType() {
        return this.type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncStatus getSyncStatus() {
        return this.syncStatus;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getChecksum() {
        return this.checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getTransactionTimestamp() {
        return this.transactionTimestamp;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getOriginDevice() {
        return this.originDevice;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setId(final UUID id) {
        this.id = id;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMember(final Member member) {
        this.member = member;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroup(final VSLAGroup group) {
        this.group = group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAmount(final BigDecimal amount) {
        this.amount = amount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setType(final TransactionType type) {
        this.type = type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSyncStatus(final SyncStatus syncStatus) {
        this.syncStatus = syncStatus;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setChecksum(final String checksum) {
        this.checksum = checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTransactionTimestamp(final Instant transactionTimestamp) {
        this.transactionTimestamp = transactionTimestamp;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setOriginDevice(final String originDevice) {
        this.originDevice = originDevice;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Transaction() {
        this.syncStatus = Transaction.$default$syncStatus();
        this.transactionTimestamp = Transaction.$default$transactionTimestamp();
    }
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Transaction(final UUID id, final Member member, final VSLAGroup group, final Meeting meeting, final BigDecimal amount, final TransactionType type, final SyncStatus syncStatus, final String checksum, final Instant transactionTimestamp, final String originDevice, final Instant createdAt) {
        this.id = id;
        this.member = member;
        this.group = group;
        this.meeting = meeting;
        this.amount = amount;
        this.type = type;
        this.syncStatus = syncStatus;
        this.checksum = checksum;
        this.transactionTimestamp = transactionTimestamp;
        this.originDevice = originDevice;
        this.createdAt = createdAt;
    }
}
