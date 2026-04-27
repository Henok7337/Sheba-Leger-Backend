package com.shebaledger.core.integration.payment.chapa;

import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.integration.payment.chapa.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChapaPaymentAdapter implements PaymentGateway {

    private final RestClient restClient;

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
                return response.data().checkoutUrl();
            }
            throw new RuntimeException("Chapa Init Failed: " + (response != null ? response.message() : "No response"));
        } catch (Exception e) {
            log.error("Error initializing Chapa payment for txRef: {}", txRef, e);
            throw new RuntimeException("Payment service currently unavailable");
        }
    }

    @Override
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
                    .body(ChapaTransferResponse.class);

            return response != null && "success".equalsIgnoreCase(response.status());
        } catch (Exception e) {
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
            
            return response != null && response.data() != null && "success".equalsIgnoreCase(response.data().transactionStatus());
        } catch (Exception e) {
            log.error("Manual verification failed for txRef: {}", txRef, e);
            return false;
        }
    }

}
