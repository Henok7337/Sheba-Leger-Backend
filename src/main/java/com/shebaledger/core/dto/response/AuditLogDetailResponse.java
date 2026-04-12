package com.shebaledger.core.dto.response;

public record AuditLogDetailResponse(
        Long logId,
        String timestampUtc,
        String actor,
        String action,
        String ipAddressOrDeviceId,
        String before,
        String after,
        String integrityChecksum
) {
}

