package com.esd.salary.service;

import com.esd.salary.entity.Employee;
import com.esd.salary.entity.Role;
import com.esd.salary.exception.ForbiddenAccessException;
import com.esd.salary.exception.InvalidGoogleTokenException;
import com.esd.salary.repository.EmployeeRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentEmployeeResolver {

    private static final String ACCOUNTS_DEPARTMENT = "Accounts";

    private final EmployeeRepository employeeRepository;

    public CurrentEmployeeResolver(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public Employee requireCurrentEmployee() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new InvalidGoogleTokenException("Authentication required.");
        }
        Employee employee = employeeRepository.findByEmailWithDepartment(authentication.getName())
                .orElseThrow(() -> new ForbiddenAccessException(
                        "Your Google account is not registered in Academic ERP."));
        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new ForbiddenAccessException(
                    "Your employee account is deactivated. Please contact the Accounts Department.");
        }
        return employee;
    }

    public Employee requireAccountsAdmin() {
        Employee employee = requireCurrentEmployee();
        if (employee.getRole() != Role.ADMIN) {
            throw new ForbiddenAccessException(
                    "Access denied. Accounts Admin privileges are required.");
        }
        if (employee.getDepartment() == null
                || !ACCOUNTS_DEPARTMENT.equalsIgnoreCase(employee.getDepartment().getName())) {
            throw new ForbiddenAccessException(
                    "Access denied. Only employees of the Accounts department may modify or disburse salaries.");
        }
        return employee;
    }
}
