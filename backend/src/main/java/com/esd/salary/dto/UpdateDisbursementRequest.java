package com.esd.salary.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateDisbursementRequest(
        @NotNull(message = "Disbursement amount is required.")
        @DecimalMin(value = "1.00", message = "Disbursement amount must be greater than 0.")
        @DecimalMax(value = "10000000.00", message = "Disbursement amount must not exceed 10,000,000.00.")
        BigDecimal amount,

        @NotNull(message = "Payment date is required.")
        LocalDate paymentDate,

        @NotBlank(message = "Description is required.")
        @Size(max = 255, message = "Description must not exceed 255 characters.")
        String description
) {
}
