package com.shebaledger.core.integration.payment.chapa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaWebhookPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    
    // TODO: Inject your actual services here
    // private final TransactionService transactionService;
    // private final MeetingContributionService contributionService;

    @PostMapping("/webhook")
    public ResponseEntity<String> handleChapaWebhook(
            @RequestHeader(value = "x-chapa-signature", required = false) String signature,
            @RequestBody String rawBody) {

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
            
            log.info("Processing webhook for Transaction Reference: {} with status: {}", txRef, payload.status());

            if ("success".equalsIgnoreCase(payload.status())) {
                // 3. Update the Ledger
                // Example Logic:
                // transactionService.confirmPayment(txRef, payload.chapaReference());
                // log.info("Ledger updated for transaction {}", txRef);
                
                return ResponseEntity.ok("Transaction Processed Successfully");
            } else {
                // transactionService.markAsFailed(txRef);
                log.warn("Transaction {} marked as failed by Chapa.", txRef);
                return ResponseEntity.ok("Failure Acknowledged");
            }

        } catch (Exception e) {
            log.error("Error processing Chapa webhook payload", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Processing Error");
        }
    }
}
