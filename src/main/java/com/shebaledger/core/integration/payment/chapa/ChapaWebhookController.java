package com.shebaledger.core.integration.payment.chapa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaWebhookPayload;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.service.PaymentProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * REST Controller to handle asynchronous notifications from Chapa.
 * This is the endpoint that ensures the ledger stays in sync with real-world money.
 */
@RestController
@RequestMapping("/v1/integration/chapa")
@RequiredArgsConstructor
@Slf4j
public class ChapaWebhookController {

    private final ChapaSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;
    private final PaymentProcessingService paymentProcessingService;
    private final TransactionRepository transactionRepository;

    @PostMapping("/webhook")
    public ResponseEntity<String> handleChapaWebhook(
            @RequestHeader(value = "x-chapa-signature", required = false) String signature,
            @RequestBody byte[] rawBodyBytes) {

        String rawBody = new String(rawBodyBytes, StandardCharsets.UTF_8);

        log.info("Incoming Chapa Webhook detected.");

        // 1. Security Check: Verify that the request actually came from Chapa
        if (!signatureVerifier.isValidSignature(rawBody, signature)) {
            log.warn("Invalid Chapa signature detected! Rejecting request.");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Invalid Signature");
        }

        try {
            // 2. Map JSON to our internal Record
            ChapaWebhookPayload payload = objectMapper.readValue(rawBody, ChapaWebhookPayload.class);
            String txRef = payload.txRef();
            
            log.info("Processing webhook for Transaction Reference: {} with status: {} and event: {}", txRef, payload.status(), payload.event());

            if (txRef == null || txRef.isBlank()) {
                log.error("Chapa webhook payload missing txRef: {}", rawBody);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Missing or empty transaction reference");
            }

            UUID transactionId;
            try {
                transactionId = UUID.fromString(txRef);
            } catch (IllegalArgumentException invalidUuid) {
                log.error("Malformed transaction reference in Chapa webhook: {}", txRef, invalidUuid);
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Malformed transaction reference");
            }

            // Check for success in either status field or event field
            boolean isSuccess = "success".equalsIgnoreCase(payload.status()) ||
                               "charge.success".equalsIgnoreCase(payload.event());

            if (isSuccess) {
                Transaction transaction = transactionRepository.findById(transactionId).orElse(null);
                if (transaction == null) {
                    log.warn("Transaction {} not found while processing webhook success event.", txRef);
                    return ResponseEntity.ok("Transaction not found; webhook ignored");
                }

                if (transaction.getSyncStatus() != Transaction.SyncStatus.PENDING) {
                    log.info("Transaction {} webhook received but current status is {}. Skipping processing.", txRef, transaction.getSyncStatus());
                    return ResponseEntity.ok("Transaction already finalized");
                }

                paymentProcessingService.processSuccessfulPayment(txRef);
                return ResponseEntity.ok("Transaction Processed Successfully");
            } else {
                Transaction transaction = transactionRepository.findByIdForUpdate(transactionId)
                        .orElse(null);
                if (transaction != null && transaction.getSyncStatus() == Transaction.SyncStatus.PENDING) {
                    transaction.setSyncStatus(Transaction.SyncStatus.FAILED);
                    transactionRepository.save(transaction);
                    log.warn("Transaction {} status updated to FAILED.", txRef);
                } else if (transaction != null) {
                    log.info("Transaction {} failure webhook ignored because current status is {}.", txRef, transaction.getSyncStatus());
                } else {
                    log.warn("Transaction {} not found for failure update.", txRef);
                }
                return ResponseEntity.ok("Failure Acknowledged");
            }

        } catch (Exception e) {
            log.error("Error processing Chapa webhook payload", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Webhook processing failed; please retry");
        }
    }
}
