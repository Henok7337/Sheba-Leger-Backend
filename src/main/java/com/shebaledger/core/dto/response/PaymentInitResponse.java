package com.shebaledger.core.dto.response;

/**
 * Result of initializing a Chapa deposit: the created transaction reference and the
 * hosted checkout URL the client opens to complete payment.
 *
 * @param txRef       the Core transaction id used as the Chapa tx reference.
 * @param checkoutUrl the Chapa checkout URL.
 */
public record PaymentInitResponse(
        String txRef,
        String checkoutUrl
) {
}
