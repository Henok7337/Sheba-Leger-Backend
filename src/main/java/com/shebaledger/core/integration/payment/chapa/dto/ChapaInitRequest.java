package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Request payload for Chapa Transaction Initialization.
 * Maps to the requirements of the Chapa v1 API.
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

    @JsonProperty("customization[title]")
    String title,

    @JsonProperty("customization[description]")
    String description
) {}
