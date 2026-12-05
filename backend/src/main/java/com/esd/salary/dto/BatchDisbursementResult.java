package com.esd.salary.dto;

import java.math.BigDecimal;
import java.util.List;

public record BatchDisbursementResult(
        String payMonth,
        int disbursedCount,
        BigDecimal totalDisbursedAmount,
        List<DisbursementResponse> disbursements
) {
}
