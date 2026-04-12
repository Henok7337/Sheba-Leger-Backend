package com.shebaledger.core.dto.response;

public record AuditLogFullRowResponse(
        Long logId,
        String timestampUtc,
        String actor,
        String action,
        String ipAddress,
        String changes,
        String integrity,
        String details,
        String before,
        String after,
        String checksum
) {
}

