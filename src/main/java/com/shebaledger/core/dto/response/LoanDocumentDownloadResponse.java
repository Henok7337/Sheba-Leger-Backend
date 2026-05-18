package com.shebaledger.core.dto.response;

import org.springframework.core.io.Resource;

public record LoanDocumentDownloadResponse(
        Resource resource,
        String contentType,
        String downloadFilename
) {
}
