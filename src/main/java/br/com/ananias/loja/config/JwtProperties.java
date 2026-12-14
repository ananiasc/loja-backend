package br.com.ananias.loja.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("loja.jwt")
public record JwtProperties(
        @NotNull @Size(min = 32, message = "deve ter pelo menos 32 caracteres") String segredo,
        @NotNull Duration validade) {
}
