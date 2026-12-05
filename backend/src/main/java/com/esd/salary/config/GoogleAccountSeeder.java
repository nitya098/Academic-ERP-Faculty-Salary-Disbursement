package com.esd.salary.config;

import com.esd.salary.entity.Role;
import com.esd.salary.repository.EmployeeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Allows configuring the Admin and Normal User Google email addresses via
 * APP_ADMIN_EMAIL and APP_NORMAL_USER_EMAIL environment variables without
 * editing SQL seed scripts manually.
 */
@Component
public class GoogleAccountSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GoogleAccountSeeder.class);

    private final EmployeeRepository employeeRepository;
    private final String adminEmail;
    private final String normalUserEmail;

    public GoogleAccountSeeder(
            EmployeeRepository employeeRepository,
            @Value("${app.seed.admin-email:}") String adminEmail,
            @Value("${app.seed.normal-user-email:}") String normalUserEmail) {
        this.employeeRepository = employeeRepository;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase();
        this.normalUserEmail = normalUserEmail == null ? "" : normalUserEmail.trim().toLowerCase();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (StringUtils.hasText(adminEmail)) {
            syncRoleEmail(Role.ADMIN, adminEmail);
        }
        if (StringUtils.hasText(normalUserEmail)) {
            syncRoleEmail(Role.USER, normalUserEmail);
        }
    }

    private void syncRoleEmail(Role role, String targetEmail) {
        if (employeeRepository.existsByEmailIgnoreCase(targetEmail)) {
            return;
        }
        employeeRepository.findFirstByRoleOrderByEmployeeIdAsc(role).ifPresent(emp -> {
            log.info("Updating {} demo account email (employeeId={}) to {}", role, emp.getEmployeeId(), targetEmail);
            emp.setEmail(targetEmail);
            employeeRepository.save(emp);
        });
    }
}
