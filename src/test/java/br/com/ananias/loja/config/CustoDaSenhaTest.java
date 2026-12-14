package br.com.ananias.loja.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CustoDaSenhaTest {

    private static final String PREFIXO_DO_CUSTO_12 = "$2a$12$";

    private final SegurancaConfig config = new SegurancaConfig();

    @Test
    void codificaComCusto12() {
        assertThat(config.passwordEncoder().encode("senha-segura")).startsWith(PREFIXO_DO_CUSTO_12);
    }

    @Test
    void usaOMesmoCustoParaEmailInexistente() {
        List<String> hashesConferidos = new ArrayList<>();
        PasswordEncoder original = config.passwordEncoder();
        PasswordEncoder observado = new PasswordEncoder() {
            @Override
            public String encode(CharSequence senha) {
                return original.encode(senha);
            }

            @Override
            public boolean matches(CharSequence senha, String hash) {
                hashesConferidos.add(hash);
                return original.matches(senha, hash);
            }
        };
        AuthenticationManager gerente = config.authenticationManager(email -> {
            throw new UsernameNotFoundException("inexistente");
        }, observado);

        assertThatThrownBy(() -> gerente.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("ninguem@loja.com", "senha-segura")))
                .isInstanceOf(BadCredentialsException.class);

        assertThat(hashesConferidos).hasSize(1).allMatch(hash -> hash.startsWith(PREFIXO_DO_CUSTO_12));
    }
}
