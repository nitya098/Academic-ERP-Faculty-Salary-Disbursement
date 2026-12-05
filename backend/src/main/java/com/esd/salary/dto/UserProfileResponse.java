package com.esd.salary.dto;

import com.esd.salary.entity.Role;

import java.math.BigDecimal;

public record UserProfileResponse(
        Long employeeId,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String title,
        String photographPath,
        BigDecimal baseSalary,
        Role role,
        boolean active,
        Long departmentId,
        String departmentName
) {
}
