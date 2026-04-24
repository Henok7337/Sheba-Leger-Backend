package com.shebaledger.core.integration.payment.chapa;

import com.shebaledger.core.integration.payment.PaymentGateway;
import com.shebaledger.core.integration.payment.chapa.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChapaPaymentAdapter implements PaymentGateway {

    private final RestTemplate restTemplate;

    @Value("${chapa.secret-key}")
    private String secretKey;

    @Value("${chapa.base-url:https://api.chapa.co/v1}")
    private String baseUrl;

    @Value("${sheba.core.webhook-base-url}")
    private String webhookBaseUrl;

    @Override
    public String initializeDeposit(UUID memberId, BigDecimal amount, String txRef, String email, String fullName) {
        String url = baseUrl + "/transaction/initialize";
        
        String[] names = fullName.split(" ", 2);
        String firstName = names[0];
        String lastName = names.length > 1 ? names[1] : "Member";

        ChapaInitRequest requestPayload = new ChapaInitRequest(
                amount,
                "ETB",
                email != null ? email : "member_" + memberId + "@shebaledger.local",
                firstName,
                lastName,
                txRef,
                webhookBaseUrl + "/v1/integration/chapa/webhook",
                webhookBaseUrl + "/payment-success",
                "Sheba Ledger Deposit",
                "VSLA Contribution for Member: " + fullName
        );

        try {
            ChapaInitResponse response = restTemplate.postForObject(url, createEntity(requestPayload), ChapaInitResponse.class);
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
                accountName, accountNumber, amount, "ETB", txRef, bankCode
        );

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, createEntity(requestPayload), String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("Chapa Transfer Failed for txRef: {}", txRef, e);
            return false;
        }
    }

    @Override
    public boolean verifyTransaction(String txRef) {
        String url = baseUrl + "/transaction/verify/" + txRef;
        
        try {
            ResponseEntity<ChapaVerifyResponse> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(getHeaders()), ChapaVerifyResponse.class);
            
            return response.getBody() != null && "success".equalsIgnoreCase(response.getBody().data().transactionStatus());
        } catch (Exception e) {
            log.error("Manual verification failed for txRef: {}", txRef, e);
            return false;
        }
    }

    private HttpHeaders getHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(secretKey);
        headers.set("Content-Type", "application/json");
        return headers;
    }

    private <T> HttpEntity<T> createEntity(T payload) {
        return new HttpEntity<>(payload, getHeaders());
    }
}
