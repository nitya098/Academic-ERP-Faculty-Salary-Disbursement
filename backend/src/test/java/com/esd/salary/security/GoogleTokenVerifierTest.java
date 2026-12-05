package com.esd.salary.security;

import com.esd.salary.exception.InvalidGoogleTokenException;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleTokenVerifierTest {

    @Test
    void rejectsMissingClientIdOrBlankToken() {
        GoogleTokenVerifier unconfigured = new GoogleTokenVerifier("", token -> null);
        assertThatThrownBy(() -> unconfigured.verify("abc"))
                .isInstanceOf(InvalidGoogleTokenException.class)
                .hasMessageContaining("GOOGLE_CLIENT_ID");

        GoogleTokenVerifier configured = new GoogleTokenVerifier("client-123", token -> null);
        assertThatThrownBy(() -> configured.verify("   "))
                .isInstanceOf(InvalidGoogleTokenException.class);
    }

    @Test
    void acceptsVerifiedEmailAndRejectsUnverifiedEmail() {
        JwtDecoder verifiedDecoder = token -> new Jwt(
                token,
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "RS256"),
                Map.of(
                        "iss", "https://accounts.google.com",
                        "aud", List.of("client-123"),
                        "email", "Admin.User@Gmail.com",
                        "email_verified", true,
                        "name", "Admin User"
                )
        );
        GoogleTokenVerifier verifier = new GoogleTokenVerifier("client-123", verifiedDecoder);
        var user = verifier.verify("valid-id-token");
        assertThat(user.email()).isEqualTo("admin.user@gmail.com");
        assertThat(user.name()).isEqualTo("Admin User");

        JwtDecoder unverifiedDecoder = token -> new Jwt(
                token,
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "RS256"),
                Map.of(
                        "email", "user@gmail.com",
                        "email_verified", false
                )
        );
        GoogleTokenVerifier unverifiedVerifier = new GoogleTokenVerifier("client-123", unverifiedDecoder);
        assertThatThrownBy(() -> unverifiedVerifier.verify("tok"))
                .isInstanceOf(InvalidGoogleTokenException.class)
                .hasMessageContaining("not verified");
    }
}
