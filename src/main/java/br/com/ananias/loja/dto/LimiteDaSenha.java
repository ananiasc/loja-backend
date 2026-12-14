package br.com.ananias.loja.dto;

import java.nio.charset.StandardCharsets;

final class LimiteDaSenha {

    private static final int LIMITE_BCRYPT_EM_BYTES = 72;

    private LimiteDaSenha() {
    }

    static boolean atende(String senha) {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= LIMITE_BCRYPT_EM_BYTES;
    }
}
