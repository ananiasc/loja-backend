package br.com.ananias.loja.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Informe o e-mail")
        @Size(max = 254, message = "O e-mail deve ter até 254 caracteres")
        @SemCaracteresDeControle
        String email,

        @NotBlank(message = "Informe a senha")
        @SemCaracteresDeControle
        String senha) {

    @AssertTrue(message = "A senha é longa demais")
    public boolean isSenhaDentroDoLimite() {
        return LimiteDaSenha.atende(senha);
    }
}
