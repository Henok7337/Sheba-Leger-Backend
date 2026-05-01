package com.shebaledger.core.integration.payment.chapa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaWebhookPayload;
import com.shebaledger.core.service.PaymentProcessingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChapaWebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ChapaSignatureVerifier signatureVerifier;

    @MockBean
    private PaymentProcessingService paymentProcessingService;

    @Test
    void handleChapaWebhook_withValidSignatureAndSuccessStatus_processesPayment() throws Exception {
        // Given
        String txRef = "TX-123";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"success\", \"event\": \"charge.success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "valid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().string("Transaction Processed Successfully"));
        
        verify(paymentProcessingService, times(1)).processSuccessfulPayment(txRef);
    }

    @Test
    void handleChapaWebhook_withValidSignatureAndChargeSuccessEvent_processesPayment() throws Exception {
        // Given
        String txRef = "TX-456";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"pending\", \"event\": \"charge.success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "valid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().string("Transaction Processed Successfully"));
        
        verify(paymentProcessingService, times(1)).processSuccessfulPayment(txRef);
    }

    @Test
    void handleChapaWebhook_withValidSignatureAndFailedStatus_acknowledgesFailure() throws Exception {
        // Given
        String txRef = "TX-789";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"failed\", \"event\": \"charge.failed\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "valid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().string("Failure Acknowledged"));
        
        verify(paymentProcessingService, never()).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withInvalidSignature_returnsForbidden() throws Exception {
        // Given
        String txRef = "TX-999";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, "invalid-signature")).thenReturn(false);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "invalid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(content().string("Invalid Signature"));
        
        verify(paymentProcessingService, never()).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withMissingSignature_returnsForbidden() throws Exception {
        // Given
        String txRef = "TX-111";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, null)).thenReturn(false);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleChapaWebhook_withInvalidJsonPayload_returnsOkWithAcknowledgment() throws Exception {
        // Given
        String invalidPayload = "{invalid json";
        
        when(signatureVerifier.isValidSignature(invalidPayload, "valid-signature")).thenReturn(true);
        
        // When & Then - Should return 200 OK to avoid Chapa retries
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "valid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidPayload))
                .andExpect(status().isOk())
                .andExpect(content().string("Webhook Acknowledged - Processing Error"));
        
        verify(paymentProcessingService, never()).processSuccessfulPayment(anyString());
    }

    @Test
    void handleChapaWebhook_withValidSignatureButProcessingThrowsException_returnsOkWithAcknowledgment() throws Exception {
        // Given
        String txRef = "TX-222";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, "valid-signature")).thenReturn(true);
        doThrow(new RuntimeException("Database error")).when(paymentProcessingService).processSuccessfulPayment(txRef);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "valid-signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().string("Webhook Acknowledged - Processing Error"));
    }

    @Test
    void handleChapaWebhook_withNullSignatureHeader_returnsForbidden() throws Exception {
        // Given
        String txRef = "TX-333";
        String payload = String.format("{\"txRef\": \"%s\", \"status\": \"success\"}", txRef);
        
        when(signatureVerifier.isValidSignature(payload, null)).thenReturn(false);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleChapaWebhook_withEmptyPayload_returnsForbidden() throws Exception {
        // Given
        String payload = "";
        
        when(signatureVerifier.isValidSignature(payload, "signature")).thenReturn(false);
        
        // When & Then
        mockMvc.perform(post("/v1/integration/chapa/webhook")
                .header("x-chapa-signature", "signature")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isForbidden());
    }
}
