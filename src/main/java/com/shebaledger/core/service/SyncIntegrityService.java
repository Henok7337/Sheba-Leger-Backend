package com.shebaledger.core.service;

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
            long canonicalAmount;
            if (amountObj instanceof Double) {
                canonicalAmount = Math.round((Double) amountObj * 100);
            } else if (amountObj instanceof Integer) {
                canonicalAmount = ((Integer) amountObj).longValue() * 100;
            } else if (amountObj instanceof Long) {
                canonicalAmount = (Long) amountObj;
            } else {
                // Fallback to BigDecimal if type is unexpected
                canonicalAmount = new BigDecimal(amountObj.toString()).multiply(new BigDecimal("100")).longValue();
            }
            
            // DELIMITED HASHING: Prevents concatenation collisions
            String dataToHash = canonicalAmount + "|" + 
                                tx.get("memberId").toString() + "|" + 
                                expectedPreviousSignature + "|" + 
                                deviceUuid;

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
        // NOTE: This SHA-256 HMAC verification is a legacy fallback.
        // MODERN APPROACH (2026+): Flutter app should cryptographically sign payloads
        // using device Secure Enclave/Keystore with ECDSA (EC Private Key).
        // Backend should verify using Java Signature.getInstance("SHA256withECDSA")
        // against member's registered public key instead of raw string hashing.
        // This prevents man-in-the-middle attacks and device compromise.
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    private void triggerIntegrityAlert(UUID groupId, UUID memberId, Map<String, Object> txData, String reason) {
        try {
            // FIX #4: Use JsonNode to let Hibernate/Jackson handle the JSON mapping without double-escaping
            JsonNode evidenceNode = objectMapper.valueToTree(txData);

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
            log.error("Error saving integrity alert: {}", e.getMessage());
        }
    }
}
