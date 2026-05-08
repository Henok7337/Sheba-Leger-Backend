package com.shebaledger.core.integration.payment.chapa;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Security component to verify the authenticity of Chapa webhooks.
 * Implements HMAC-SHA256 verification as required by Chapa's security protocol.
 */
@Component
@Slf4j
public class ChapaSignatureVerifier {

    @Value("${chapa.secret-key}")
    private String secretKey;

    private SecretKeySpec secretKeySpec;

    @PostConstruct
    public void init() {
        // Cache the key spec (thread-safe)
        this.secretKeySpec = new SecretKeySpec(
            secretKey.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256"
        );
    }

    /**
     * Verifies if the provided signature matches the HMAC-SHA256 hash of the payload.
     * * @param payload The raw JSON body received in the webhook request.
     * @param signature The signature sent in the Chapa header.
     * @return true if the signature is valid, false otherwise.
     */
    public boolean isValidSignature(String payload, String signature) {
        if (signature == null || payload == null) {
            return false;
        }

        try {
            // Instantiate a new Mac per thread (Mac is not thread-safe)
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(secretKeySpec);

            byte[] hashBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String calculatedSignature = HexFormat.of().formatHex(hashBytes);

            // Use constant-time comparison to prevent timing attacks
            return MessageDigest.isEqual(
                calculatedSignature.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            log.error("Error verifying Chapa signature", e);
            return false;
        }
    }
}
