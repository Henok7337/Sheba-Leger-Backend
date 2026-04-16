package com.shebaledger.fraud_detection.dto.projection;

import java.util.UUID;

/**
 * CliqueProjection
 * FIXED: Interface-based projection for type-safe Native Query results.
 */
public interface CliqueProjection {
    String getDeviceId();
    UUID getUserId();
    Long getHitCount(); // Handles PostgreSQL BigInteger/Long conversion automatically
}
