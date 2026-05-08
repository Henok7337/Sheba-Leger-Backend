package com.shebaledger.core.integration.payment.chapa;

import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.integration.payment.chapa.dto.*;
import com.shebaledger.core.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChapaPaymentAdapter implements PaymentGateway {

    private final RestClient restClient;
    private final TransactionRepository transactionRepository;

    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile long circuitOpenUntil = 0L;
    private static final int MAX_CONSECUTIVE_FAILURES = 3;
    private static final Duration CIRCUIT_OPEN_DURATION = Duration.ofSeconds(60);

    @Value("${chapa.secret-key}")
    private String secretKey;

    @Value("${chapa.base-url:https://api.chapa.co/v1}")
    private String baseUrl;

    @Value("${chapa.currency:ETB}")
    private String currency;

    @Value("${sheba.core.webhook-base-url}")
    private String webhookBaseUrl;

    @Override
    public String initializeDeposit(UUID memberId, BigDecimal amount, String txRef, String email, String fullName, String returnUrl) {
        UUID transactionId = parseTransactionId(txRef);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found for txRef: " + txRef));

        if (transaction.getSyncStatus() != Transaction.SyncStatus.PENDING) {
            throw new IllegalArgumentException("Transaction " + txRef + " is not in a valid state for initialization: " + transaction.getSyncStatus());
        }

        ensureCircuitClosed();
        String url = baseUrl + "/transaction/initialize";
        
        String[] names = fullName.split(" ", 2);
        String firstName = names[0];
        String lastName = names.length > 1 ? names[1] : "Member";

        ChapaInitRequest requestPayload = new ChapaInitRequest(
                amount,
                currency,
                email != null ? email : "member_" + memberId + "@shebaledger.local",
                firstName,
                lastName,
                txRef,
                webhookBaseUrl + "/v1/integration/chapa/webhook",
                returnUrl,
                "Sheba Ledger Deposit",
                "VSLA Contribution for Member: " + fullName
        );

        try {
            // Modern RestClient fluent API
            ChapaInitResponse response = restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .body(requestPayload)
                    .retrieve()
                    .body(ChapaInitResponse.class);

            if (response != null && "success".equalsIgnoreCase(response.status())) {
                onChapaCallSuccess();
                return response.data().checkoutUrl();
            }
            onChapaCallFailure();
            throw new RuntimeException("Chapa Init Failed: " + (response != null ? response.message() : "No response"));
        } catch (IllegalStateException e) {
            log.warn("Chapa circuit open while initializing deposit for txRef {}: {}", txRef, e.getMessage());
            throw new RuntimeException("Payment gateway temporarily unavailable", e);
        } catch (IllegalArgumentException e) {
            log.error("Invalid transaction reference for Chapa initializeDeposit: {}", txRef, e);
            throw e;
        } catch (Exception e) {
            onChapaCallFailure();
            log.error("Error initializing Chapa payment for txRef: {}", txRef, e);
            throw new RuntimeException("Payment service currently unavailable");
        }
    }

    private UUID parseTransactionId(String txRef) {
        if (txRef == null || txRef.isBlank()) {
            throw new IllegalArgumentException("Transaction reference is required");
        }
        try {
            return UUID.fromString(txRef);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed transaction reference: " + txRef, ex);
        }
    }

    @Override
    public boolean transferFunds(UUID memberId, BigDecimal amount, String txRef, String accountName, String accountNumber, String bankCode) {
        String url = baseUrl + "/transfers";
        
        ChapaTransferRequest requestPayload = new ChapaTransferRequest(
                accountName, accountNumber, amount, currency, txRef, bankCode
        );

        ensureCircuitClosed();
        try {
            ChapaTransferResponse response = restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .body(requestPayload)
                    .retrieve()
                    .body(ChapaTransferResponse.class);

            boolean success = response != null && "success".equalsIgnoreCase(response.status());
            if (success) {
                onChapaCallSuccess();
            } else {
                onChapaCallFailure();
            }
            return success;
        } catch (IllegalStateException e) {
            log.warn("Chapa circuit open while transferring funds for txRef {}: {}", txRef, e.getMessage());
            return false;
        } catch (Exception e) {
            onChapaCallFailure();
            log.error("Chapa Transfer Failed for txRef: {}", txRef, e);
            return false;
        }
    }

    @Override
    public boolean verifyTransaction(String txRef) {
        String url = baseUrl + "/transaction/verify/" + txRef;
        
        try {
            ChapaVerifyResponse response = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .retrieve()
                    .body(ChapaVerifyResponse.class);

            boolean verified = response != null && response.data() != null && "success".equalsIgnoreCase(response.data().transactionStatus());
            if (verified) {
                onChapaCallSuccess();
            } else {
                onChapaCallFailure();
            }
            return verified;
        } catch (Exception e) {
            onChapaCallFailure();
            log.error("Manual verification failed for txRef: {}", txRef, e);
            return false;
        }
    }

    private void ensureCircuitClosed() {
        long now = System.currentTimeMillis();
        if (circuitOpenUntil > now) {
            throw new IllegalStateException("Payment gateway circuit is open until " + circuitOpenUntil);
        }
    }

    private void onChapaCallSuccess() {
        consecutiveFailures.set(0);
    }

    private void onChapaCallFailure() {
        int failures = consecutiveFailures.incrementAndGet();
        if (failures >= MAX_CONSECUTIVE_FAILURES) {
            circuitOpenUntil = System.currentTimeMillis() + CIRCUIT_OPEN_DURATION.toMillis();
            log.warn("Chapa circuit breaker opened for {} ms after {} consecutive failures.", CIRCUIT_OPEN_DURATION.toMillis(), failures);
        }
    }

}
