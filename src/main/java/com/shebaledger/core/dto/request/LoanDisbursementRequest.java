package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to disburse an approved loan (cash-out) to a member's bank/wallet via Chapa transfer.
 *
 * @param accountName   the recipient account holder name.
 * @param accountNumber the recipient account/wallet number.
 * @param bankCode      the Chapa bank/institution code for the recipient.
 */
public record LoanDisbursementRequest(
        @NotBlank String accountName,
        @NotBlank String accountNumber,
        @NotBlank String bankCode
) {
}
