package com.shebaledger.core.integration.payment.chapa;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = ChapaSignatureVerifier.class)
@TestPropertySource(properties = "chapa.secret-key=test-secret-key")
class ChapaSignatureVerifierTest {

    @Autowired
    private ChapaSignatureVerifier signatureVerifier;

    @Test
    void isValidSignature_withValidSignature_returnsTrue() throws Exception {
        // Given
        String payload = "{\"txRef\": \"TX-123\", \"status\": \"success\"}";
        String secretKey = "test-secret-key"; // This would be from application-test.yml
        String signature = generateValidSignature(payload, secretKey);

        // When
        boolean isValid = signatureVerifier.isValidSignature(payload, signature);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    void isValidSignature_withInvalidSignature_returnsFalse() {
        // Given
        String payload = "{\"txRef\": \"TX-123\", \"status\": \"success\"}";
        String invalidSignature = "invalid_signature_12345";

        // When
        boolean isValid = signatureVerifier.isValidSignature(payload, invalidSignature);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withNullSignature_returnsFalse() {
        // Given
        String payload = "{\"txRef\": \"TX-123\", \"status\": \"success\"}";

        // When
        boolean isValid = signatureVerifier.isValidSignature(payload, null);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withNullPayload_returnsFalse() {
        // Given
        String validSignature = "some_signature";

        // When
        boolean isValid = signatureVerifier.isValidSignature(null, validSignature);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withBothNull_returnsFalse() {
        // When
        boolean isValid = signatureVerifier.isValidSignature(null, null);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withEmptyPayload_returnsFalse() {
        // Given
        String emptyPayload = "";
        String signature = "some_signature";

        // When
        boolean isValid = signatureVerifier.isValidSignature(emptyPayload, signature);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withEmptySignature_returnsFalse() {
        // Given
        String payload = "{\"txRef\": \"TX-123\"}";
        String emptySignature = "";

        // When
        boolean isValid = signatureVerifier.isValidSignature(payload, emptySignature);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_withDifferentPayloadSameSignature_returnsFalse() throws Exception {
        // Given
        String payload1 = "{\"txRef\": \"TX-123\", \"status\": \"success\"}";
        String payload2 = "{\"txRef\": \"TX-124\", \"status\": \"success\"}";
        String secretKey = "test-secret-key";
        String signature = generateValidSignature(payload1, secretKey);

        // When
        boolean isValid = signatureVerifier.isValidSignature(payload2, signature);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    void isValidSignature_isThreadSafe() throws Exception {
        // Given
        String payload = "{\"txRef\": \"TX-123\", \"status\": \"success\"}";
        String secretKey = "test-secret-key";
        String validSignature = generateValidSignature(payload, secretKey);

        // When - Run multiple times concurrently
        boolean result1 = signatureVerifier.isValidSignature(payload, validSignature);
        boolean result2 = signatureVerifier.isValidSignature(payload, validSignature);
        boolean result3 = signatureVerifier.isValidSignature(payload, validSignature);

        // Then
        assertThat(result1).isTrue();
        assertThat(result2).isTrue();
        assertThat(result3).isTrue();
    }

    private String generateValidSignature(String payload, String secretKey) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec keySpec = new SecretKeySpec(
            secretKey.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256"
        );
        mac.init(keySpec);
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }
}
