package com.shebaledger.core.integration.payment.chapa.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Request payload for Chapa Payout/Transfer.
 * Enables the VSLA to send funds directly to a member's bank or mobile wallet.
 */
public record ChapaTransferRequest(
    @JsonProperty("account_name") 
    String accountName,

    @JsonProperty("account_number") 
    String accountNumber,

    BigDecimal amount,
    
    String currency,
    
    @JsonProperty("reference") 
    String reference, // This is your internal tx_ref

    @JsonProperty("bank_code") 
    String bankCode
) {}
