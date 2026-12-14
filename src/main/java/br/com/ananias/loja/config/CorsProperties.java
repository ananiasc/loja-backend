package br.com.ananias.loja.config;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties("loja.cors")
public record CorsProperties(@NotNull List<String> origens) {
}
