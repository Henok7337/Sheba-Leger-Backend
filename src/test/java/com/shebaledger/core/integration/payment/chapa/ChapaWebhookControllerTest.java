package com.shebaledger.core.integration.payment.chapa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaWebhookPayload;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.service.PaymentProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChapaWebhookControllerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ChapaSignatureVerifier signatureVerifier;

    @Mock
    private PaymentProcessingService paymentProcessingService;

    @Mock
    private TransactionRepository transactionRepository;

    private ChapaWebhookController controller;

    @BeforeEach
    void setUp() {
        controller = new ChapaWebhookController(signatureVerifier, objectMapper, paymentProcessingService, transactionRepository);
    }

    @Test
    void handleChapaWebhook_withValidSignatureAndSuccessStatus_processesPayment() throws Exception {
        String txRef = "TX-123";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"success\", \"event\": \"charge.success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);

        ResponseEntity<String> response = controller.handleChapaWebhook("valid-signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Transaction Processed Successfully");
        verify(paymentProcessingService, times(1)).processSuccessfulPayment(txRef);
    }

    @Test
    void handleChapaWebhook_withValidSignatureAndChargeSuccessEvent_processesPayment() throws Exception {
        String txRef = "TX-456";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"pending\", \"event\": \"charge.success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);

        ResponseEntity<String> response = controller.handleChapaWebhook("valid-signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Transaction Processed Successfully");
        verify(paymentProcessingService, times(1)).processSuccessfulPayment(txRef);
    }

    @Test
    void handleChapaWebhook_withValidSignatureAndFailedStatus_acknowledgesFailure() throws Exception {
        String txRef = "TX-789";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"failed\", \"event\": \"charge.failed\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);

        ResponseEntity<String> response = controller.handleChapaWebhook("valid-signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Failure Acknowledged");
        verify(paymentProcessingService, times(0)).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withInvalidSignature_returnsForbidden() {
        String txRef = "TX-999";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, "invalid-signature")).thenReturn(false);

        ResponseEntity<String> response = controller.handleChapaWebhook("invalid-signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isEqualTo("Invalid Signature");
        verify(paymentProcessingService, times(0)).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withMissingSignature_returnsForbidden() {
        String txRef = "TX-111";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, null)).thenReturn(false);

        ResponseEntity<String> response = controller.handleChapaWebhook(null, payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleChapaWebhook_withInvalidJsonPayload_returnsOkWithAcknowledgment() {
        String invalidPayload = "{invalid json";

        when(signatureVerifier.isValidSignature(invalidPayload, "valid-signature")).thenReturn(true);

        ResponseEntity<String> response = controller.handleChapaWebhook("valid-signature", invalidPayload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Webhook Acknowledged - Processing Error");
        verify(paymentProcessingService, times(0)).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withValidSignatureButProcessingThrowsException_returnsOkWithAcknowledgment() {
        String txRef = "TX-222";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);
        doThrow(new RuntimeException("Database error")).when(paymentProcessingService).processSuccessfulPayment(txRef);

        ResponseEntity<String> response = controller.handleChapaWebhook("valid-signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("Webhook Acknowledged - Processing Error");
    }

    @Test
    void handleChapaWebhook_withNullSignatureHeader_returnsForbidden() {
        String txRef = "TX-333";
        String payload = String.format("{\"tx_ref\": \"%s\", \"status\": \"success\"}", txRef);

        when(signatureVerifier.isValidSignature(payload, null)).thenReturn(false);

        ResponseEntity<String> response = controller.handleChapaWebhook(null, payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleChapaWebhook_withEmptyPayload_returnsForbidden() {
        String payload = "";

        when(signatureVerifier.isValidSignature(payload, "signature")).thenReturn(false);

        ResponseEntity<String> response = controller.handleChapaWebhook("signature", payload.getBytes(StandardCharsets.UTF_8));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
