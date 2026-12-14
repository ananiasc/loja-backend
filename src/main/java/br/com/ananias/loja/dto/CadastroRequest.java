package br.com.ananias.loja.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record CadastroRequest(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "O nome deve ter até 120 caracteres")
        String nome,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 254, message = "O e-mail deve ter até 254 caracteres")
        String email,

        @NotBlank(message = "Informe a senha")
        @Size(min = 8, message = "A senha deve ter pelo menos 8 caracteres")
        String senha) {

    private static final int LIMITE_BCRYPT_EM_BYTES = 72;

    @AssertTrue(message = "A senha é longa demais")
    public boolean isSenhaDentroDoLimite() {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= LIMITE_BCRYPT_EM_BYTES;
    }
}
