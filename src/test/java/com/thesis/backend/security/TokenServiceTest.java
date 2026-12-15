package com.thesis.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

class TokenServiceTest {

    private static final String SECRET = "test-secret-0123456789abcdef0123456789";

    private final JwtProperties props = new JwtProperties(SECRET, "thesis-backend", Duration.ofMinutes(15));
    private final JwtConfig config = new JwtConfig(props);
    private final TokenService tokenService = new TokenService(config.jwtEncoder(), props);
    private final JwtDecoder decoder = config.jwtDecoder();

    @Test
    void issuedTokenDecodesWithSubjectRolesAndIssuer() {
        TokenService.IssuedToken issued = tokenService.issueAccessToken("user-123", List.of("ADMIN"));

        Jwt jwt = decoder.decode(issued.accessToken());

        assertThat(jwt.getSubject()).isEqualTo("user-123");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("thesis-backend");
        assertThat(issued.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtProperties otherProps = new JwtProperties("another-secret-0123456789abcdef01234", "thesis-backend",
                Duration.ofMinutes(15));
        String foreign = new TokenService(new JwtConfig(otherProps).jwtEncoder(), otherProps)
                .issueAccessToken("attacker", List.of("ADMIN"))
                .accessToken();

        assertThatThrownBy(() -> decoder.decode(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() {
        JwtProperties otherIssuer = new JwtProperties(SECRET, "someone-else", Duration.ofMinutes(15));
        String token = new TokenService(config.jwtEncoder(), otherIssuer)
                .issueAccessToken("user-123", List.of())
                .accessToken();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> new JwtProperties("too-short", "x", Duration.ofMinutes(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
