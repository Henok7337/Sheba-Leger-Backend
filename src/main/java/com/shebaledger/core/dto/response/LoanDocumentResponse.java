package com.shebaledger.core.dto.response;

import java.time.Instant;
import java.util.UUID;

public record LoanDocumentResponse(
        UUID documentId,
        UUID loanId,
        String documentType,
        String fileName,
        String contentType,
        String originalFilename,
        Instant uploadedAt
) {
}
