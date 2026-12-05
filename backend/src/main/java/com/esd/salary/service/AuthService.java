package com.esd.salary.service;

import com.esd.salary.dto.AuthResponse;
import com.esd.salary.dto.UserProfileResponse;
import com.esd.salary.entity.Employee;
import com.esd.salary.exception.ForbiddenAccessException;
import com.esd.salary.repository.EmployeeRepository;
import com.esd.salary.security.GoogleTokenVerifier;
import com.esd.salary.security.JwtService;
import com.esd.salary.security.TokenDenylist;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;

@Service
public class AuthService {

    private final GoogleTokenVerifier googleTokenVerifier;
    private final EmployeeRepository employeeRepository;
    private final JwtService jwtService;
    private final TokenDenylist tokenDenylist;
    private final CurrentEmployeeResolver currentEmployeeResolver;

    public AuthService(GoogleTokenVerifier googleTokenVerifier,
                       EmployeeRepository employeeRepository,
                       JwtService jwtService,
                       TokenDenylist tokenDenylist,
                       CurrentEmployeeResolver currentEmployeeResolver) {
        this.googleTokenVerifier = googleTokenVerifier;
        this.employeeRepository = employeeRepository;
        this.jwtService = jwtService;
        this.tokenDenylist = tokenDenylist;
        this.currentEmployeeResolver = currentEmployeeResolver;
    }

    @Transactional(readOnly = true)
    public AuthResponse loginWithGoogle(String idToken) {
        GoogleTokenVerifier.VerifiedGoogleUser googleUser = googleTokenVerifier.verify(idToken);

        Employee employee = employeeRepository.findByEmailWithDepartment(googleUser.email())
                .orElseThrow(() -> new ForbiddenAccessException(
                        "Account '" + googleUser.email()
                                + "' is not authorized in Academic ERP. Contact the Accounts Admin."));

        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new ForbiddenAccessException(
                    "Employee account '" + googleUser.email() + "' is inactive and cannot sign in.");
        }

        String token = jwtService.generateToken(employee);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                toProfile(employee)
        );
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return;
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            return;
        }
        try {
            Claims claims = jwtService.parseToken(token);
            Date expiration = claims.getExpiration();
            Instant expiresAt = expiration != null ? expiration.toInstant() : Instant.now();
            tokenDenylist.revoke(claims.getId(), expiresAt);
        } catch (JwtException | IllegalArgumentException ignored) {
            // Token already invalid or expired; logout remains idempotent.
        }
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser() {
        return toProfile(currentEmployeeResolver.requireCurrentEmployee());
    }

    public static UserProfileResponse toProfile(Employee emp) {
        return new UserProfileResponse(
                emp.getEmployeeId(),
                emp.getFirstName(),
                emp.getLastName(),
                emp.getFullName(),
                emp.getEmail(),
                emp.getTitle(),
                emp.getPhotographPath(),
                emp.getBaseSalary(),
                emp.getRole(),
                Boolean.TRUE.equals(emp.getActive()),
                emp.getDepartment().getDepartmentId(),
                emp.getDepartment().getName()
        );
    }
}
