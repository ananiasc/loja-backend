package br.com.ananias.loja.dto;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

public record TokenResponse(String token, String tipo, Instant expiraEm) {

    public static TokenResponse de(Jwt jwt) {
        return new TokenResponse(jwt.getTokenValue(), "Bearer", jwt.getExpiresAt());
    }
}
