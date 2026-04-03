package com.shebaledger.core.dto.response;

import java.math.BigDecimal;

public record ShareOutDocumentRowResponse(
		String memberName,
		BigDecimal shares,
		BigDecimal savings,
		BigDecimal loans,
		BigDecimal finalPayOut
) {
}

