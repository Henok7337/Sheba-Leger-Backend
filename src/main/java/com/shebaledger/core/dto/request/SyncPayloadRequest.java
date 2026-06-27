package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncPayloadRequest {
    private UUID groupId;

    @NotNull
    @Size(min = 1, max = 50)
    private List<TransactionEntry> transactions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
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
    }
}
