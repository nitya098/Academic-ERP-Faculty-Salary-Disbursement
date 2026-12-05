package com.esd.salary.dto;

public record DepartmentResponse(
        Long departmentId,
        String name,
        Integer capacity
) {
}
