package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request to start a Chapa deposit (cash-in) for the authenticated member.
 * The member and group are resolved from the caller's token, not the body.
 *
 * @param amount    the deposit amount (ETB); must be positive.
 * @param returnUrl where Chapa redirects the member after payment (optional).
 * @param email     contact email for the Chapa receipt (optional; defaulted when absent).
 */
public record InitializeDepositRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        String returnUrl,
        String email
) {
}
