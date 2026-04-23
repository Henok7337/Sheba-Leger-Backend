package com.shebaledger.core.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ProfileImageResponse(
        UUID memberId,
        String fileName,
        String contentType,
        String originalFilename,
        Instant uploadedAt
) {
}

