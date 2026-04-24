package com.shebaledger.core.integration.payment;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Core interface for digital financial movements.
 * This abstraction allows the VSLA to handle deposits and loans 
 * regardless of the specific provider.
 */
public interface PaymentGateway {

    /**
     * Cash-In: Initializes a deposit link for a member.
     * @return The URL where the member completes the payment.
     */
    String initializeDeposit(UUID memberId, BigDecimal amount, String txRef, String email, String fullName, String returnUrl);

    /**
     * Cash-Out: Disburses a loan from the VSLA account to a member's wallet/bank.
     * @return true if the transfer request was successfully queued by the provider.
     */
    boolean transferFunds(UUID memberId, BigDecimal amount, String txRef, String accountName, String accountNumber, String bankCode);

    /**
     * Verification: Manually checks a transaction's status (Fallback for missed webhooks).
     */
    boolean verifyTransaction(String txRef);
}
