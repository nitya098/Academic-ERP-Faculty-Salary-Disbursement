package com.esd.salary.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DisbursementResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String employeeEmail,
        String employeeTitle,
        String departmentName,
        String payMonth,
        LocalDate paymentDate,
        BigDecimal amount,
        String description,
        String disbursedByName,
        String disbursedByEmail,
        Instant createdAt,
        Instant updatedAt
) {
}
