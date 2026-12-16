package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.exception.MuitasTentativasException;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.service.AutenticacaoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AutenticacaoController.class)
@TesteDeController
class LimitesDaAutenticacaoTest {

    private static final String LOGIN = "/api/autenticacao/login";
    private static final String CADASTRO = "/api/autenticacao/cadastro";
    private static final String SENHA = "senha-segura";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AutenticacaoService autenticacao;

    @ParameterizedTest
    @CsvSource({"PT15M, 900", "PT14M0.001S, 841", "PT0.01S, 1"})
    void responde429ComEsperaEmSegundosInteiros(Duration espera, String segundos) throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new MuitasTentativasException(espera));

        mvc.perform(post(LOGIN)
                        .header("Origin", "http://localhost:4200")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("", "maria@loja.com", "senha-errada")))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("Muitas tentativas"))
                .andExpect(jsonPath("$.detail").value("Muitas tentativas. Tente novamente mais tarde"))
                .andExpect(header().string("Retry-After", segundos))
                .andExpect(header().string("Access-Control-Expose-Headers", "Retry-After"));
    }

    @Test
    void usaOIpDaConexaoEIgnoraOIpInformadoPeloCliente() throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new BadCredentialsException("inválida"));

        mvc.perform(post(LOGIN)
                        .with(ip("198.51.100.4"))
                        .header("X-Forwarded-For", "10.0.0.99")
                        .header("Forwarded", "for=10.0.0.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("", "encaminhado@loja.com", "senha-errada")))
                .andExpect(status().isUnauthorized());

        verify(autenticacao).entrar("encaminhado@loja.com", "senha-errada", "198.51.100.4");
    }

    @Test
    void passaOIpDaConexaoAoCadastro() throws Exception {
        given(autenticacao.cadastrar("Maria", "maria@loja.com", SENHA, "198.51.100.5"))
                .willReturn(new ClienteResponse(1L, "Maria", "maria@loja.com"));

        enviar(CADASTRO, corpo("Maria", "maria@loja.com", SENHA)).andExpect(status().isCreated());
    }

    @Test
    void limitaOsCadastrosComRetryAfter() throws Exception {
        given(autenticacao.cadastrar(any(), any(), any(), any()))
                .willThrow(new MuitasTentativasException(Duration.ofHours(1)));

        enviar(CADASTRO, corpo("Maria", "maria@loja.com", SENHA))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "3600"));
    }

    @Test
    void pedeNovaTentativaQuandoNaoHaVagaParaConferirSenha() throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new SemVagaException());

        enviar(LOGIN, corpo("", "maria@loja.com", SENHA))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "1"))
                .andExpect(jsonPath("$.detail").value("Serviço ocupado. Tente novamente em instantes"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\\u0000", "\\n", "\\u007f"})
    void recusaCaracteresDeControleNosCampos(String controle) throws Exception {
        enviar(LOGIN, corpo("Maria", "maria" + controle + "@loja.com", SENHA)).andExpect(status().isBadRequest());
        enviar(LOGIN, corpo("Maria", "maria@loja.com", SENHA + controle)).andExpect(status().isBadRequest());
        enviar(CADASTRO, corpo("Ma" + controle + "ria", "maria@loja.com", SENHA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("nome"));
        enviar(CADASTRO, corpo("Maria", "maria" + controle + "@loja.com", SENHA)).andExpect(status().isBadRequest());
        enviar(CADASTRO, corpo("Maria", "maria@loja.com", SENHA + controle)).andExpect(status().isBadRequest());

        verifyNoInteractions(autenticacao);
    }

    @Test
    void limitaOsCamposDoLogin() throws Exception {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new BadCredentialsException("inválida"));
        String dominio = "@loja.com";
        String emailNoLimite = "a".repeat(254 - dominio.length()) + dominio;

        enviar(LOGIN, corpo("", emailNoLimite, "a".repeat(72))).andExpect(status().isUnauthorized());
        enviar(LOGIN, corpo("", "a" + emailNoLimite, SENHA)).andExpect(status().isBadRequest());
        enviar(LOGIN, corpo("", "maria@loja.com", "ç".repeat(37))).andExpect(status().isBadRequest());

        verify(autenticacao).entrar(emailNoLimite, "a".repeat(72), "198.51.100.5");
    }

    private ResultActions enviar(String rota, String corpo) throws Exception {
        return mvc.perform(post(rota)
                .with(ip("198.51.100.5"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private static RequestPostProcessor ip(String endereco) {
        return request -> {
            request.setRemoteAddr(endereco);
            return request;
        };
    }

    private static String corpo(String nome, String email, String senha) {
        return """
                {"nome": "%s", "email": "%s", "senha": "%s"}
                """.formatted(nome, email, senha);
    }
}
