package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Builder
@Data
public class SyncPayloadRequest {
    private UUID groupId;
    @NotNull
    @Size(min = 1, max = 50)
    private List<TransactionEntry> transactions;


    @Builder
    @Data
    public static class TransactionEntry {
        private String txId;
        private String memberId;
        @NotNull
        private BigDecimal amount;
        @NotBlank
        private String type;
        @NotNull
        private Instant transactionTimestamp;
        private String checksum;


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public static class TransactionEntryBuilder {
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String txId;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String memberId;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private BigDecimal amount;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String type;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private Instant transactionTimestamp;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String checksum;

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            TransactionEntryBuilder() {
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder txId(final String txId) {
                this.txId = txId;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder memberId(final String memberId) {
                this.memberId = memberId;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder amount(final BigDecimal amount) {
                this.amount = amount;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder type(final String type) {
                this.type = type;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder transactionTimestamp(final Instant transactionTimestamp) {
                this.transactionTimestamp = transactionTimestamp;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder checksum(final String checksum) {
                this.checksum = checksum;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public SyncPayloadRequest.TransactionEntry build() {
                return new SyncPayloadRequest.TransactionEntry(this.txId, this.memberId, this.amount, this.type, this.transactionTimestamp, this.checksum);
            }

            @java.lang.Override
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public java.lang.String toString() {
                return "SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder(txId=" + this.txId + ", memberId=" + this.memberId + ", amount=" + this.amount + ", type=" + this.type + ", transactionTimestamp=" + this.transactionTimestamp + ", checksum=" + this.checksum + ")";
            }
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public static SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder builder() {
            return new SyncPayloadRequest.TransactionEntry.TransactionEntryBuilder();
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getTxId() {
            return this.txId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getMemberId() {
            return this.memberId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BigDecimal getAmount() {
            return this.amount;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getType() {
            return this.type;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public Instant getTransactionTimestamp() {
            return this.transactionTimestamp;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getChecksum() {
            return this.checksum;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setTxId(final String txId) {
            this.txId = txId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setMemberId(final String memberId) {
            this.memberId = memberId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setAmount(final BigDecimal amount) {
            this.amount = amount;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setType(final String type) {
            this.type = type;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setTransactionTimestamp(final Instant transactionTimestamp) {
            this.transactionTimestamp = transactionTimestamp;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setChecksum(final String checksum) {
            this.checksum = checksum;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public boolean equals(final java.lang.Object o) {
            if (o == this) return true;
            if (!(o instanceof SyncPayloadRequest.TransactionEntry)) return false;
            final SyncPayloadRequest.TransactionEntry other = (SyncPayloadRequest.TransactionEntry) o;
            if (!other.canEqual((java.lang.Object) this)) return false;
            final java.lang.Object this$txId = this.getTxId();
            final java.lang.Object other$txId = other.getTxId();
            if (this$txId == null ? other$txId != null : !this$txId.equals(other$txId)) return false;
            final java.lang.Object this$memberId = this.getMemberId();
            final java.lang.Object other$memberId = other.getMemberId();
            if (this$memberId == null ? other$memberId != null : !this$memberId.equals(other$memberId)) return false;
            final java.lang.Object this$amount = this.getAmount();
            final java.lang.Object other$amount = other.getAmount();
            if (this$amount == null ? other$amount != null : !this$amount.equals(other$amount)) return false;
            final java.lang.Object this$type = this.getType();
            final java.lang.Object other$type = other.getType();
            if (this$type == null ? other$type != null : !this$type.equals(other$type)) return false;
            final java.lang.Object this$transactionTimestamp = this.getTransactionTimestamp();
            final java.lang.Object other$transactionTimestamp = other.getTransactionTimestamp();
            if (this$transactionTimestamp == null ? other$transactionTimestamp != null : !this$transactionTimestamp.equals(other$transactionTimestamp)) return false;
            final java.lang.Object this$checksum = this.getChecksum();
            final java.lang.Object other$checksum = other.getChecksum();
            if (this$checksum == null ? other$checksum != null : !this$checksum.equals(other$checksum)) return false;
            return true;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        protected boolean canEqual(final java.lang.Object other) {
            return other instanceof SyncPayloadRequest.TransactionEntry;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public int hashCode() {
            final int PRIME = 59;
            int result = 1;
            final java.lang.Object $txId = this.getTxId();
            result = result * PRIME + ($txId == null ? 43 : $txId.hashCode());
            final java.lang.Object $memberId = this.getMemberId();
            result = result * PRIME + ($memberId == null ? 43 : $memberId.hashCode());
            final java.lang.Object $amount = this.getAmount();
            result = result * PRIME + ($amount == null ? 43 : $amount.hashCode());
            final java.lang.Object $type = this.getType();
            result = result * PRIME + ($type == null ? 43 : $type.hashCode());
            final java.lang.Object $transactionTimestamp = this.getTransactionTimestamp();
            result = result * PRIME + ($transactionTimestamp == null ? 43 : $transactionTimestamp.hashCode());
            final java.lang.Object $checksum = this.getChecksum();
            result = result * PRIME + ($checksum == null ? 43 : $checksum.hashCode());
            return result;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SyncPayloadRequest.TransactionEntry(txId=" + this.getTxId() + ", memberId=" + this.getMemberId() + ", amount=" + this.getAmount() + ", type=" + this.getType() + ", transactionTimestamp=" + this.getTransactionTimestamp() + ", checksum=" + this.getChecksum() + ")";
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public TransactionEntry() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public TransactionEntry(final String txId, final String memberId, final BigDecimal amount, final String type, final Instant transactionTimestamp, final String checksum) {
            this.txId = txId;
            this.memberId = memberId;
            this.amount = amount;
            this.type = type;
            this.transactionTimestamp = transactionTimestamp;
            this.checksum = checksum;
        }
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SyncPayloadRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID groupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<TransactionEntry> transactions;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SyncPayloadRequestBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncPayloadRequest.SyncPayloadRequestBuilder groupId(final UUID groupId) {
            this.groupId = groupId;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncPayloadRequest.SyncPayloadRequestBuilder transactions(final List<TransactionEntry> transactions) {
            this.transactions = transactions;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncPayloadRequest build() {
            return new SyncPayloadRequest(this.groupId, this.transactions);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SyncPayloadRequest.SyncPayloadRequestBuilder(groupId=" + this.groupId + ", transactions=" + this.transactions + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SyncPayloadRequest.SyncPayloadRequestBuilder builder() {
        return new SyncPayloadRequest.SyncPayloadRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getGroupId() {
        return this.groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<TransactionEntry> getTransactions() {
        return this.transactions;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupId(final UUID groupId) {
        this.groupId = groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTransactions(final List<TransactionEntry> transactions) {
        this.transactions = transactions;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SyncPayloadRequest)) return false;
        final SyncPayloadRequest other = (SyncPayloadRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$groupId = this.getGroupId();
        final java.lang.Object other$groupId = other.getGroupId();
        if (this$groupId == null ? other$groupId != null : !this$groupId.equals(other$groupId)) return false;
        final java.lang.Object this$transactions = this.getTransactions();
        final java.lang.Object other$transactions = other.getTransactions();
        if (this$transactions == null ? other$transactions != null : !this$transactions.equals(other$transactions)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof SyncPayloadRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $groupId = this.getGroupId();
        result = result * PRIME + ($groupId == null ? 43 : $groupId.hashCode());
        final java.lang.Object $transactions = this.getTransactions();
        result = result * PRIME + ($transactions == null ? 43 : $transactions.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "SyncPayloadRequest(groupId=" + this.getGroupId() + ", transactions=" + this.getTransactions() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncPayloadRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncPayloadRequest(final UUID groupId, final List<TransactionEntry> transactions) {
        this.groupId = groupId;
        this.transactions = transactions;
    }
}
