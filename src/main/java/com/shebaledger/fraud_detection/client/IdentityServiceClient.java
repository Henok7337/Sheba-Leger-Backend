package com.shebaledger.fraud_detection.client;

import java.util.Map;
import java.util.UUID;

public interface IdentityServiceClient {
    void suspendUser(UUID userId, Map<String, String> payload);
}

