package com.shebaledger.fraud_detection.client;

import java.util.UUID;

public interface FinancialCoreClient {
    int getRecentTransactionCount(UUID userId, UUID tenantId, int hours);
}

