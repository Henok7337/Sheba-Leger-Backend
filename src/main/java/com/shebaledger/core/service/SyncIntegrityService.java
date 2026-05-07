package com.shebaledger.core.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.FraudAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SyncIntegrityService
 * FIXED: Canonical Hash Chaining to prevent Flutter/Java serialization mismatches.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncIntegrityService {

    private final FraudAlertRepository alertRepository;
    private final ObjectMapper objectMapper;

    public boolean verifyChainIntegrity(List<Map<String, Object>> transactions, String deviceUuid, UUID groupId) {
        String expectedPreviousSignature = "ROOT_BLOCK";

        for (Map<String, Object> tx : transactions) {
            if (tx.get("signature") == null || tx.get("amount") == null || tx.get("memberId") == null) {
                log.error("Malformatted sync: Missing integrity keys.");
                triggerIntegrityAlert(groupId, null, tx, "Structural Failure: Missing keys");
                return false;
            }

            String providedSignature = (String) tx.get("signature");
            
            // CANONICALIZATION: Convert amount to cents (long) to match Flutter's integer-based hashing
            // PERFORMANCE: Direct casting instead of BigDecimal string manipulation
            // Jackson typically deserializes amounts as Double, so we multiply by 100 and cast
            Object amountObj = tx.get("amount");
            BigDecimal amountDecimal = new BigDecimal(amountObj.toString());
            long canonicalAmount = amountDecimal.multiply(new BigDecimal("100")).longValueExact();
            
            // DELIMITED HASHING: Prevents concatenation collisions
            String dataToHash = canonicalAmount + "|" + 
                                tx.get("memberId").toString() + "|" + 
                                expectedPreviousSignature + "|" + 
                                deviceUuid;

            // TODO (2026+): ECDSA Verification Migration
            // Replace legacy SHA-256 with ECDSA signature verification when ready.
            // Uncommment the ECDSA block below and inject MemberRepository to fetch the member's public key.
            //
            // UUID memberId = UUID.fromString(tx.get("memberId").toString());
            // Member member = memberRepository.findById(memberId).orElseThrow(...);
            // PublicKey memberKey = decodeECPublicKey(member.getPublicKeyPem());
            // boolean isValid = verifyECDSASignature(
            //     dataToHash.getBytes(StandardCharsets.UTF_8), 
            //     Base64.getDecoder().decode(providedSignature), 
            //     memberKey
            // );
            //
            // if (!isValid) {
            //     log.error("ECDSA verification failed for member {} — possible tampering detected", memberId);
            //     triggerIntegrityAlert(groupId, memberId, tx, "ECDSA Signature Verification Failed");
            //     return false;
            // }

            // CURRENT (2026): SHA-256 Hash-Chain (legacy, backward compatible)
            String calculatedSignature = calculateHash(dataToHash);

            if (!calculatedSignature.equals(providedSignature)) {
                log.error("Hash-Chain Breach! Expected: {}, Found: {}", calculatedSignature, providedSignature);
                UUID memberId = UUID.fromString(tx.get("memberId").toString());
                triggerIntegrityAlert(groupId, memberId, tx, "Hash-Chain Breach: Signature mismatch");
                return false;
            }
            expectedPreviousSignature = calculatedSignature;
        }
        return true;
    }

    private String calculateHash(String input) {
        // NOTE: This SHA-256 verification is a legacy fallback for backwards compatibility.
        // 
        // MODERN APPROACH (2026+): Flutter app signs payloads using device Secure Enclave/Keystore 
        // with ECDSA (EC Private Key). Backend verifies using verifyECDSASignature().
        // 
        // For ECDSA verification to work:
        // 1. Flutter app must use: Signature("SHA256withECDSA").sign(dataBytes)
        // 2. Backend retrieves member's registered EC Public Key from database
        // 3. Backend uses verifyECDSASignature(memberId, dataBytes, signatureBytes)
        // 
        // This prevents man-in-the-middle attacks and device compromise better than HMAC.
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    /**
     * ECDSA Signature Verification (2026+ Standard)
     * 
     * Verifies that a payload was signed by the member's device using the member's private key.
     * The member's public key is stored in the database during device registration.
     * 
     * @param dataToSign The original data bytes that were signed
     * @param signatureBytes The ECDSA signature bytes from the device (DER encoded)
     * @param memberPublicKey The member's registered EC public key
     * @return true if signature is valid, false otherwise
     */
    public boolean verifyECDSASignature(byte[] dataToSign, byte[] signatureBytes, PublicKey memberPublicKey) {
        try {
            Signature sig = Signature.getInstance("SHA256withECDSA");
            sig.initVerify(memberPublicKey);
            sig.update(dataToSign);
            return sig.verify(signatureBytes);
        } catch (Exception ex) {
            log.error("ECDSA signature verification failed: {}", ex.getMessage());
            return false;
        }
    }

    /**
     * Decodes a Base64-encoded EC public key string into a PublicKey object.
     * Expected format: Base64-encoded X.509 SubjectPublicKeyInfo (SPKI) format
     * 
     * @param publicKeyPem Base64 (or PEM format) EC public key string
     * @return PublicKey object suitable for ECDSA verification
     */
    public PublicKey decodeECPublicKey(String publicKeyPem) {
        try {
            // Remove PEM headers if present
            String cleaned = publicKeyPem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
            
            byte[] decodedKey = Base64.getDecoder().decode(cleaned);
            java.security.KeyFactory keyFactory = java.security.KeyFactory.getInstance("EC");
            java.security.spec.X509EncodedKeySpec keySpec = new java.security.spec.X509EncodedKeySpec(decodedKey);
            return keyFactory.generatePublic(keySpec);
        } catch (Exception ex) {
            log.error("Failed to decode EC public key: {}", ex.getMessage());
            throw new RuntimeException("Invalid EC public key format", ex);
        }
    }

    private void triggerIntegrityAlert(UUID groupId, UUID memberId, Map<String, Object> txData, String reason) {
        try {
            // FIX #4: Normalize any nested JSON strings so they are stored as structured JSON, not escaped strings.
            Map<String, Object> normalizedTxData = normalizeTransactionData(txData);
            JsonNode evidenceNode = objectMapper.valueToTree(normalizedTxData);

            VSLAGroup group = new VSLAGroup();
            if (groupId != null) {
                group.setId(groupId);
            }
            Member member = new Member();
            if (memberId != null) {
                member.setId(memberId);
            }

            FraudAlert alert = FraudAlert.builder()
                    .group(group)
                    .member(member)
                    .alertType(FraudAlert.AlertType.INSIDER_FRAUD)
                    .severity(FraudAlert.Severity.CRITICAL)
                    .riskScore(1.0)
                    .justification(reason)
                    .description("Local data tampering detected via canonical hash verification.")
                    .isActive(true)
                    .evidenceData(evidenceNode)
                    .build();

            alertRepository.save(alert);
        } catch (Exception e) {
            log.error("Error saving integrity alert: {}", e.getMessage(), e);
        }
    }

    private Map<String, Object> normalizeTransactionData(Map<String, Object> txData) {
        Map<String, Object> normalized = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : txData.entrySet()) {
            normalized.put(entry.getKey(), normalizeValue(entry.getValue()));
        }
        return normalized;
    }

    private Object normalizeValue(Object value) {
        if (value instanceof String s) {
            String trimmed = s.trim();
            if ((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]"))) {
                try {
                    return objectMapper.readTree(trimmed);
                } catch (JsonProcessingException ignored) {
                    return s;
                }
            }
            return s;
        }
        if (value instanceof Map<?, ?> mapValue) {
            Map<String, Object> nested = new java.util.LinkedHashMap<>();
            for (Map.Entry<?, ?> nestedEntry : mapValue.entrySet()) {
                nested.put(String.valueOf(nestedEntry.getKey()), normalizeValue(nestedEntry.getValue()));
            }
            return nested;
        }
        if (value instanceof List<?> listValue) {
            List<Object> normalizedList = new java.util.ArrayList<>();
            for (Object item : listValue) {
                normalizedList.add(normalizeValue(item));
            }
            return normalizedList;
        }
        return value;
    }
}
