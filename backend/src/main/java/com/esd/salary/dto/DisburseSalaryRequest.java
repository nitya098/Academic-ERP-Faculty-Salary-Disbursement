package com.esd.salary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DisburseSalaryRequest(
        @NotEmpty(message = "Select at least one faculty member for salary disbursement.")
        List<@NotNull(message = "Faculty ID cannot be null.") Long> employeeIds,

        @NotBlank(message = "Pay month is required (YYYY-MM).")
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Pay month must be in YYYY-MM format.")
        String payMonth,

        @NotNull(message = "Payment date is required.")
        LocalDate paymentDate,

        @NotBlank(message = "Disbursement description is required.")
        @Size(max = 255, message = "Description must not exceed 255 characters.")
        String description,

        Map<Long, BigDecimal> customAmounts
) {
}
