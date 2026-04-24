package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Response payload for Transaction Verification.
 * Used to confirm the actual status of a payment directly from Chapa's servers.
 */
public record ChapaVerifyResponse(
    String message,
    String status,
    Data data
) {
    public record Data(
        @JsonProperty("status") 
        String transactionStatus, // e.g., "success", "failed", "pending"

        BigDecimal amount,
        String currency,
        
        @JsonProperty("tx_ref") 
        String txRef,
        
        @JsonProperty("reference")
        String chapaReference
    ) {}
}
