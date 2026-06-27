package com.shebaledger.core.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.dto.response.AuditLogResponse;
import com.shebaledger.core.entity.AuditLog;
import com.shebaledger.core.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {
    private final AuditLogRepository auditRepo;
    private final ObjectMapper objectMapper;

    @Transactional
    public AuditLog log(String actorId, String action, String entityType, UUID entityId, Object preValue, Object postValue) {
        try {
            String pre = preValue != null ? objectMapper.writeValueAsString(preValue) : null;
            String post = postValue != null ? objectMapper.writeValueAsString(postValue) : null;
            String prevChecksum = auditRepo.findTopByOrderByLogIdDesc().map(AuditLog::getChecksum).orElse("GENESIS");
            Instant now = Instant.now();
            String checksum = computeChecksum(prevChecksum, actorId, action, entityId != null ? entityId.toString() : "null", String.valueOf(now.toEpochMilli()));
            String ip = extractIpAddress();
            AuditLog entry = AuditLog.builder().actorId(actorId).actorName(actorId).action(action).entityType(entityType).entityId(entityId).preValue(pre).postValue(post).checksum(checksum).ipAddress(ip).eventTimestamp(now).build();
            return auditRepo.save(entry);
        } catch (Exception ex) {
            log.error("Failed to write audit log for action {}: {}", action, ex.getMessage());
            return null;
        }
    }

    @Transactional
    public AuditLog logWithContext(String actorId, String actorName, String action,
                                   String entityType, UUID entityId,
                                   Object preValue, Object postValue,
                                   String ipAddress, String deviceId, Instant eventTimestamp) {
        try {
            String pre = preValue != null ? objectMapper.writeValueAsString(preValue) : null;
            String post = postValue != null ? objectMapper.writeValueAsString(postValue) : null;
            String prevChecksum = auditRepo.findTopByOrderByLogIdDesc().map(AuditLog::getChecksum).orElse("GENESIS");
            Instant ts = eventTimestamp != null ? eventTimestamp : Instant.now();
            String checksum = computeChecksum(prevChecksum, actorId, action,
                    entityId != null ? entityId.toString() : "null",
                    String.valueOf(ts.toEpochMilli()));
            AuditLog entry = AuditLog.builder()
                    .actorId(actorId)
                    .actorName(actorName != null ? actorName : actorId)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .preValue(pre)
                    .postValue(post)
                    .checksum(checksum)
                    .ipAddress(ipAddress)
                    .deviceId(deviceId)
                    .eventTimestamp(ts)
                    .build();
            return auditRepo.save(entry);
        } catch (Exception ex) {
            log.error("Failed to write external audit log for action {}: {}", action, ex.getMessage());
            return null;
        }
    }

    public Page<AuditLogResponse> getLogs(String actorId, String entityType, UUID entityId, Instant from, Instant to, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("logId").descending());
        Page<AuditLog> entries;
        if (entityId != null) {
            entries = auditRepo.findByEntityId(entityId, pageable);
        } else if (actorId != null) {
            entries = auditRepo.findByActorId(actorId, pageable);
        } else if (entityType != null) {
            entries = auditRepo.findByEntityType(entityType, pageable);
        } else if (from != null || to != null) {
            Instant f = from != null ? from : Instant.EPOCH;
            Instant t = to != null ? to : Instant.now();
            entries = auditRepo.findByDateRange(f, t, pageable);
        } else {
            entries = auditRepo.findAll(pageable);
        }
        return entries.map(this::toResponse);
    }

    public boolean verifyChainIntegrity(Long fromLogId, Long toLogId) {
        int page = 0;
        String expected = "GENESIS";
        while (true) {
            Page<AuditLog> entries = auditRepo.findAll(PageRequest.of(page, 1000, Sort.by("logId").ascending()));
            if (!entries.hasContent()) {
                break;
            }
            for (AuditLog entry : entries.getContent()) {
                String computed = computeChecksum(expected, entry.getActorId(), entry.getAction(), entry.getEntityId() != null ? entry.getEntityId().toString() : "null", String.valueOf(entry.getEventTimestamp().toEpochMilli()));
                if (!computed.equals(entry.getChecksum())) {
                    log.error("Audit chain integrity BROKEN at logId {}", entry.getLogId());
                    return false;
                }
                expected = entry.getChecksum();
            }
            if (!entries.hasNext()) {
                break;
            }
            page++;
        }
        return true;
    }

    private String computeChecksum(String... parts) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(String.join("|", parts).getBytes());
            byte[] hash = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception ex) {
            return UUID.randomUUID().toString();
        }
    }

    private String extractIpAddress() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String forwarded = attrs.getRequest().getHeader("X-Forwarded-For");
                if (forwarded != null) return forwarded.split(",")[0].trim();
                return attrs.getRequest().getRemoteAddr();
            }
        } catch (Exception ignored) {
        }
        return "SYSTEM";
    }

    private AuditLogResponse toResponse(AuditLog a) {
        return AuditLogResponse.builder().logId(a.getLogId()).actorId(a.getActorId()).actorName(a.getActorName()).action(a.getAction()).entityType(a.getEntityType()).entityId(a.getEntityId()).preValue(a.getPreValue()).postValue(a.getPostValue()).checksum(a.getChecksum()).ipAddress(a.getIpAddress()).eventTimestamp(a.getEventTimestamp()).build();
    }

}
