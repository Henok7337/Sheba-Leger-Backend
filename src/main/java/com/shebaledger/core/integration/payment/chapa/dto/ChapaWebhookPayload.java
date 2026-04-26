package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * The payload sent by Chapa to the Sheba Ledger webhook endpoint.
 * Contains final confirmation of funds movement.
 */
public record ChapaWebhookPayload(
    @JsonProperty("first_name") String firstName,
    @JsonProperty("last_name") String lastName,
    BigDecimal amount,
    String currency,
    @JsonProperty("status") String status, // "success" or "failed"
    @JsonProperty("event") String event, // Alternative: "charge.success" or "charge.failed"
    @JsonProperty("tx_ref") String txRef,
    @JsonProperty("reference") String chapaReference,
    @JsonProperty("email") String email,
    @JsonProperty("mobile") String mobile
) {}
