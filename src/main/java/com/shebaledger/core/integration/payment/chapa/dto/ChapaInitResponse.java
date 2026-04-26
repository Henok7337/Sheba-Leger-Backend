package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response payload from Chapa following a successful initialization.
 * The 'checkoutUrl' is the link used by the mobile app to display the payment UI.
 */
public record ChapaInitResponse(
    String message,
    String status,
    Data data
) {
    public record Data(
        @JsonProperty("checkout_url") 
        String checkoutUrl
    ) {}
}
