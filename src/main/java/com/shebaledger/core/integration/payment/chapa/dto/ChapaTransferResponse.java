package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response payload from Chapa following a transfer request.
 * Used to verify if the transfer was successfully queued.
 */
public record ChapaTransferResponse(
    String message,
    String status,
    Data data
) {
    public record Data(
        @JsonProperty("reference")
        String reference
    ) {}
}