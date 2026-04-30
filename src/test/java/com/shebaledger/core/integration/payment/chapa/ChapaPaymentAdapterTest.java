package com.shebaledger.core.integration.payment.chapa;

import com.shebaledger.core.integration.payment.chapa.dto.ChapaInitResponse;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaInitResponseData;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaTransferResponse;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaVerifyResponse;
import com.shebaledger.core.integration.payment.chapa.dto.ChapaVerifyResponseData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ChapaPaymentAdapterTest {

    @Autowired
    private ChapaPaymentAdapter chapaPaymentAdapter;

    @MockitoBean
    private RestClient restClient;

    @MockitoBean
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @MockitoBean
    private RestClient.RequestBodySpec requestBodySpec;

    @MockitoBean
    private RestClient.ResponseSpec responseSpec;

    @Test
    void initializeDeposit_withValidData_returnsCheckoutUrl() {
        // Given
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(100.00);
        String txRef = "TX-123";
        String email = "test@example.com";
        String fullName = "John Doe";
        String returnUrl = "http://example.com/return";

        ChapaInitResponse mockResponse = new ChapaInitResponse(
                "success",
                "Payment initialized",
                new ChapaInitResponseData("https://checkout.chapa.co/123")
        );

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any())).thenReturn(responseSpec);
        when(responseSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ChapaInitResponse.class)).thenReturn(mockResponse);

        // When
        String result = chapaPaymentAdapter.initializeDeposit(memberId, amount, txRef, email, fullName, returnUrl);

        // Then
        assertThat(result).isEqualTo("https://checkout.chapa.co/123");
    }

    @Test
    void transferFunds_withValidData_returnsTrue() {
        // Given
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(50.00);
        String txRef = "TX-456";
        String accountName = "John Doe";
        String accountNumber = "1234567890";
        String bankCode = "001";

        ChapaTransferResponse mockResponse = new ChapaTransferResponse(
                "success",
                "Transfer successful",
                "transfer_123"
        );

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any())).thenReturn(responseSpec);
        when(responseSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ChapaTransferResponse.class)).thenReturn(mockResponse);

        // When
        boolean result = chapaPaymentAdapter.transferFunds(memberId, amount, txRef, accountName, accountNumber, bankCode);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void verifyTransaction_withValidTxRef_returnsTrue() {
        // Given
        String txRef = "TX-789";

        ChapaVerifyResponseData data = new ChapaVerifyResponseData(
                "success",
                "Payment verified",
                "tx_123",
                "TX-789"
        );

        ChapaVerifyResponse mockResponse = new ChapaVerifyResponse(
                "success",
                "Transaction verified",
                data
        );

        when(restClient.get()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(responseSpec);
        when(responseSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ChapaVerifyResponse.class)).thenReturn(mockResponse);

        // When
        boolean result = chapaPaymentAdapter.verifyTransaction(txRef);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void verifyTransaction_withFailedStatus_returnsFalse() {
        // Given
        String txRef = "TX-999";

        ChapaVerifyResponseData data = new ChapaVerifyResponseData(
                "failed",
                "Payment failed",
                "tx_999",
                "TX-999"
        );

        ChapaVerifyResponse mockResponse = new ChapaVerifyResponse(
                "success",
                "Transaction checked",
                data
        );

        when(restClient.get()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(responseSpec);
        when(responseSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ChapaVerifyResponse.class)).thenReturn(mockResponse);

        // When
        boolean result = chapaPaymentAdapter.verifyTransaction(txRef);

        // Then
        assertThat(result).isFalse();
    }
}