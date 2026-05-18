package com.shebaledger.core.integration.payment.chapa;
import java.util.UUID;
import java.math.BigDecimal;

import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.integration.payment.chapa.dto.*;
import com.shebaledger.core.repository.TransactionRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChapaPaymentAdapter implements PaymentGateway {

    private final RestClient restClient;
    private final TransactionRepository transactionRepository;

    @Value("${chapa.secret-key}")
    private String secretKey;

    @Value("${chapa.base-url:https://api.chapa.co/v1}")
    private String baseUrl;

    @Value("${chapa.currency:ETB}")
    private String currency;

    @Value("${sheba.core.webhook-base-url}")
    private String webhookBaseUrl;

    @Override
    @CircuitBreaker(name = "chapa")
    public String initializeDeposit(UUID memberId, BigDecimal amount, String txRef, String email, String fullName, String returnUrl) {
        UUID transactionId = parseTransactionId(txRef);
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found for txRef: " + txRef));

        if (transaction.getSyncStatus() != Transaction.SyncStatus.PENDING) {
            throw new IllegalArgumentException("Transaction " + txRef + " is not in a valid state for initialization: " + transaction.getSyncStatus());
        }

        String url = baseUrl + "/transaction/initialize";
        
        String[] names = fullName.split(" ", 2);
        String firstName = names[0];
        String lastName = names.length > 1 ? names[1] : "Member";

        // Construct payload conforming to the corrected nested Customization record structure
        ChapaInitRequest requestPayload = new ChapaInitRequest(
                amount,
                currency,
                email != null ? email : "member_" + memberId + "@shebaledger.local",
                firstName,
                lastName,
                txRef,
                webhookBaseUrl + "/v1/integration/chapa/webhook",
                returnUrl,
                new ChapaInitRequest.Customization(
                    "Sheba Ledger Deposit",
                    "VSLA Contribution for Member: " + fullName
                )
        );

        try {
            ChapaInitResponse response = restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .body(requestPayload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        log.error("Chapa API Initialization returned error status code: {} - Status Text: {}", 
                                res.getStatusCode(), res.getStatusText());
                    })
                    .body(ChapaInitResponse.class);

            if (response != null && "success".equalsIgnoreCase(response.status())) {
                return response.data().checkoutUrl();
            }
            throw new RuntimeException("Chapa Init Failed: " + (response != null ? response.message() : "No response"));
        } catch (IllegalArgumentException e) {
            log.error("Invalid transaction reference for Chapa initializeDeposit: {}", txRef, e);
            throw e;
        } catch (Exception e) {
            log.error("Error initializing Chapa payment for txRef: {}. Internal Message: {}", txRef, e.getMessage(), e);
            throw new RuntimeException("Payment service currently unavailable due to gateway integration issues.");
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
    @CircuitBreaker(name = "chapa")
    public boolean transferFunds(UUID memberId, BigDecimal amount, String txRef, String accountName, String accountNumber, String bankCode) {
        String url = baseUrl + "/transfers";
        
        ChapaTransferRequest requestPayload = new ChapaTransferRequest(
                accountName, accountNumber, amount, currency, txRef, bankCode
        );

        try {
            ChapaTransferResponse response = restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .body(requestPayload)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        log.error("Chapa API Fund Transfer returned error status code: {} - Status Text: {}", 
                                res.getStatusCode(), res.getStatusText());
                    })
                    .body(ChapaTransferResponse.class);

            return response != null && "success".equalsIgnoreCase(response.status());
        } catch (Exception e) {
            log.error("Chapa Transfer Failed for txRef: {}. Internal Message: {}", txRef, e.getMessage(), e);
            return false;
        }
    }

    @Override
    @CircuitBreaker(name = "chapa")
    public boolean verifyTransaction(String txRef) {
        String url = baseUrl + "/transaction/verify/" + txRef;
        
        try {
            ChapaVerifyResponse response = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + secretKey)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        log.error("Chapa API Verification returned error status code: {} - Status Text: {}", 
                                res.getStatusCode(), res.getStatusText());
                    })
                    .body(ChapaVerifyResponse.class);

            return response != null && response.data() != null && "success".equalsIgnoreCase(response.data().transactionStatus());
        } catch (Exception e) {
            log.error("Manual verification failed for txRef: {}. Internal Message: {}", txRef, e.getMessage(), e);
            return false;
        }
    }
}
