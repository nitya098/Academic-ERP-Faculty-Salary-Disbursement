package com.esd.salary.security;

import com.esd.salary.exception.InvalidGoogleTokenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

/**
 * Verifies Google Identity Services (OIDC) ID tokens:
 * 1. RS256 signature against Google's JWK set
 * 2. Expiration (exp)
 * 3. Issuer (iss is accounts.google.com or https://accounts.google.com)
 * 4. Audience (aud matches configured app.google.client-id)
 * 5. Verified email (email_verified == true)
 */
@Component
public class GoogleTokenVerifier {

    private static final Set<String> ALLOWED_ISSUERS = Set.of(
            "https://accounts.google.com",
            "accounts.google.com"
    );

    private final String clientId;
    private final String jwkSetUri;
    private volatile JwtDecoder decoder;

    @org.springframework.beans.factory.annotation.Autowired
    public GoogleTokenVerifier(
            @Value("${app.google.client-id:}") String clientId,
            @Value("${app.google.jwk-set-uri:https://www.googleapis.com/oauth2/v3/certs}") String jwkSetUri) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.jwkSetUri = jwkSetUri;
    }

    GoogleTokenVerifier(String clientId, JwtDecoder customDecoder) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.jwkSetUri = "";
        this.decoder = customDecoder;
    }

    public VerifiedGoogleUser verify(String idToken) {
        if (!StringUtils.hasText(clientId)) {
            throw new InvalidGoogleTokenException(
                    "Google OAuth Client ID is not configured on the server (GOOGLE_CLIENT_ID).");
        }
        if (!StringUtils.hasText(idToken)) {
            throw new InvalidGoogleTokenException("Google ID token is missing.");
        }

        try {
            Jwt jwt = getOrCreateDecoder().decode(idToken.trim());
            Boolean emailVerified = jwt.getClaim("email_verified");
            String email = jwt.getClaimAsString("email");
            String name = jwt.getClaimAsString("name");

            if (!Boolean.TRUE.equals(emailVerified)) {
                throw new InvalidGoogleTokenException("Google account email is not verified.");
            }
            if (!StringUtils.hasText(email)) {
                throw new InvalidGoogleTokenException("Google ID token does not contain an email claim.");
            }

            return new VerifiedGoogleUser(
                    email.trim().toLowerCase(),
                    StringUtils.hasText(name) ? name.trim() : email.trim().toLowerCase()
            );
        } catch (JwtException ex) {
            throw new InvalidGoogleTokenException("Invalid or expired Google ID token.");
        }
    }

    private JwtDecoder getOrCreateDecoder() {
        JwtDecoder current = this.decoder;
        if (current == null) {
            synchronized (this) {
                current = this.decoder;
                if (current == null) {
                    NimbusJwtDecoder nimbus = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
                    nimbus.setJwtValidator(buildValidator());
                    this.decoder = nimbus;
                    current = nimbus;
                }
            }
        }
        return current;
    }

    private OAuth2TokenValidator<Jwt> buildValidator() {
        OAuth2TokenValidator<Jwt> issuerValidator = jwt -> {
            String iss = jwt.getIssuer() != null ? jwt.getIssuer().toString() : jwt.getClaimAsString("iss");
            if (iss != null && ALLOWED_ISSUERS.contains(iss)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Untrusted Google token issuer", null));
        };

        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> {
            List<String> audiences = jwt.getAudience();
            if (audiences != null && audiences.contains(clientId)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Google token audience does not match app client ID", null));
        };

        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                issuerValidator,
                audienceValidator
        );
    }

    public record VerifiedGoogleUser(String email, String name) {
    }
}
