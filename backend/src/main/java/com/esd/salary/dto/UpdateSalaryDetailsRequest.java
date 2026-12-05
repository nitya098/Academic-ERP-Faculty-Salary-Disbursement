package com.esd.salary.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateSalaryDetailsRequest(
        @NotNull(message = "Base salary is required.")
        @DecimalMin(value = "1.00", message = "Base salary must be greater than 0.")
        @DecimalMax(value = "10000000.00", message = "Base salary must not exceed 10,000,000.00.")
        BigDecimal baseSalary,

        @NotBlank(message = "Designation / title is required.")
        @Size(max = 100, message = "Title must not exceed 100 characters.")
        String title,

        @NotNull(message = "Active status is required.")
        Boolean active
) {
}
