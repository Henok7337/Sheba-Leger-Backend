package com.shebaledger.core.dto.response;

import java.math.BigDecimal;

public record DefaulterReportRowResponse(
        String memberName,
        String loanId,
        BigDecimal outstanding,
        int missedPayments,
        long daysOverdue,
        BigDecimal totalDefaultedAmount
) {
}

