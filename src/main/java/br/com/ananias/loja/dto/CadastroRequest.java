package br.com.ananias.loja.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "O nome deve ter até 120 caracteres")
        @SemCaracteresDeControle
        String nome,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 254, message = "O e-mail deve ter até 254 caracteres")
        @SemCaracteresDeControle
        String email,

        @NotBlank(message = "Informe a senha")
        @Size(min = 8, message = "A senha deve ter pelo menos 8 caracteres")
        @SemCaracteresDeControle
        String senha) {

    @AssertTrue(message = "A senha é longa demais")
    public boolean isSenhaDentroDoLimite() {
        return LimiteDaSenha.atende(senha);
    }
}
