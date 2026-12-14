package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeIntegracao;
import br.com.ananias.loja.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
class LimitesDaAutenticacaoTest {

    private static final String LOGIN = "/api/autenticacao/login";
    private static final String CADASTRO = "/api/autenticacao/cadastro";
    private static final String SENHA = "senha-segura";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClienteRepository clientes;

    @BeforeEach
    void limpar() {
        clientes.deleteAll();
    }

    @Test
    void responde429IgualParaEmailExistenteEInexistente() throws Exception {
        cadastrar("maria@loja.com", "198.51.100.1").andExpect(status().isCreated());

        MockHttpServletResponse existente = esgotarLogin("maria@loja.com", "198.51.100.2");
        MockHttpServletResponse inexistente = esgotarLogin("ninguem@loja.com", "198.51.100.3");

        assertThat(existente.getContentAsString()).isEqualTo(inexistente.getContentAsString());
        assertThat(existente.getHeaderNames()).isEqualTo(inexistente.getHeaderNames());
    }

    @Test
    void ignoraOIpInformadoPeloCliente() throws Exception {
        for (int i = 0; i < 5; i++) {
            entrarComIpEncaminhado("10.0.0." + i).andExpect(status().isUnauthorized());
        }

        entrarComIpEncaminhado("10.0.0.99").andExpect(status().isTooManyRequests());
    }

    @Test
    void limitaOsCadastrosPorIp() throws Exception {
        cadastrar("maria@loja.com", "198.51.100.5").andExpect(status().isCreated());
        for (int i = 0; i < 9; i++) {
            cadastrar("maria@loja.com", "198.51.100.5").andExpect(status().isConflict());
        }

        cadastrar("maria@loja.com", "198.51.100.5")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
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
    }

    @Test
    void limitaOsCamposDoLogin() throws Exception {
        String dominio = "@loja.com";
        String emailNoLimite = "a".repeat(254 - dominio.length()) + dominio;

        enviar(LOGIN, corpo("", emailNoLimite, "a".repeat(72))).andExpect(status().isUnauthorized());
        enviar(LOGIN, corpo("", "a" + emailNoLimite, SENHA)).andExpect(status().isBadRequest());
        enviar(LOGIN, corpo("", "maria@loja.com", "ç".repeat(37))).andExpect(status().isBadRequest());
    }

    private MockHttpServletResponse esgotarLogin(String email, String ip) throws Exception {
        for (int i = 0; i < 5; i++) {
            entrar(email, ip).andExpect(status().isUnauthorized());
        }
        MockHttpServletResponse resposta = entrar(email, ip)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value("Muitas tentativas. Tente novamente mais tarde"))
                .andExpect(header().string("Access-Control-Expose-Headers", "Retry-After"))
                .andReturn().getResponse();
        assertThat(Integer.parseInt(resposta.getHeader("Retry-After"))).isBetween(840, 900);
        return resposta;
    }

    private ResultActions entrar(String email, String ip) throws Exception {
        return mvc.perform(post(LOGIN)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .header("Origin", "http://localhost:4200")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo("", email, "senha-errada")));
    }

    private ResultActions entrarComIpEncaminhado(String encaminhado) throws Exception {
        return mvc.perform(post(LOGIN)
                .with(request -> {
                    request.setRemoteAddr("198.51.100.4");
                    return request;
                })
                .header("X-Forwarded-For", encaminhado)
                .header("Forwarded", "for=" + encaminhado)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo("", "encaminhado@loja.com", "senha-errada")));
    }

    private ResultActions cadastrar(String email, String ip) throws Exception {
        return mvc.perform(post(CADASTRO)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo("Maria", email, SENHA)));
    }

    private ResultActions enviar(String rota, String corpo) throws Exception {
        return mvc.perform(post(rota)
                .with(request -> {
                    request.setRemoteAddr("198.51.100.6");
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private static String corpo(String nome, String email, String senha) {
        return """
                {"nome": "%s", "email": "%s", "senha": "%s"}
                """.formatted(nome, email, senha);
    }
}
