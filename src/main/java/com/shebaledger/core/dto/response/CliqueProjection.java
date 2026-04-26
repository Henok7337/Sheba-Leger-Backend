package com.shebaledger.core.dto.response;

import java.util.UUID;

/**
 * CliqueProjection
 * INTEGRATED: Interface-based projection for type-safe Native Query results.
 * Used by the GraphAnalysisService to detect hardware-sharing collusion.
 */
public interface CliqueProjection {
    
    // The Hardware/Device ID shared between accounts
    String getDeviceId();
    
    // The specific Member ID involved in the clique
    UUID getUserId();
    
    // The frequency of transactions from this specific device
    Long getHitCount(); 
}
