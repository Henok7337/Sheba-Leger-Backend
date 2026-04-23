package com.shebaledger.fraud_detection.client;

import com.shebaledger.core.repository.TransactionRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Component
public class LocalFinancialCoreClient implements FinancialCoreClient {

    private final TransactionRepository transactionRepository;

    public LocalFinancialCoreClient(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Override
    public int getRecentTransactionCount(UUID userId, UUID tenantId, int hours) {
        Instant since = Instant.now().minus(hours, ChronoUnit.HOURS);
        return (int) transactionRepository.countRecentByMember(userId, since);
    }
}

