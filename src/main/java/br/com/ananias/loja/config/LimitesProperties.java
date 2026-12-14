package br.com.ananias.loja.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("loja.limites")
public record LimitesProperties(
        @Positive int loginPorEmail,
        @Positive int loginPorIp,
        @NotNull @DurationMin(seconds = 1) Duration loginJanela,
        @Positive int cadastroPorIp,
        @NotNull @DurationMin(seconds = 1) Duration cadastroJanela,
        @Positive int maximoDeEntradas,
        @Positive int senhasSimultaneas,
        @NotNull @DurationMin Duration esperaPorVaga) {
}
