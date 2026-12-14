package br.com.ananias.loja.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@Validated
@ConfigurationProperties("loja.imagens")
public record ImagensProperties(
        @NotNull URI endpoint,
        @NotBlank String bucket,
        @NotBlank String chaveAcesso,
        @NotBlank String chaveSecreta) {
}
