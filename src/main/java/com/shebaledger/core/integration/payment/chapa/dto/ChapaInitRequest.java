package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Request payload for Chapa Transaction Initialization.
 * Maps structurally to the object layout required by the Chapa v1 API.
 */
public record ChapaInitRequest(
    BigDecimal amount,
    String currency,
    String email,

    @JsonProperty("first_name") 
    String firstName,

    @JsonProperty("last_name") 
    String lastName,

    @JsonProperty("tx_ref") 
    String txRef,

    @JsonProperty("callback_url") 
    String callbackUrl,

    @JsonProperty("return_url") 
    String returnUrl,

    @JsonProperty("customization")
    Customization customization
) {
    /**
     * Nested structure to handle correct JSON serialization structure
     * for Chapa's UI display preferences.
     */
    public record Customization(
        String title,
        String description
    ) {}
}
