package br.com.ananias.loja.controller;

import br.com.ananias.loja.PedidoSemTamanhoInformado;
import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.service.AutenticacaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AutenticacaoController.class)
@TesteDeController
class TamanhoDoCorpoTest {

    private static final String LOGIN = "/api/autenticacao/login";
    private static final int TAMANHO_MAXIMO = 16 * 1024;
    private static final String JSON = "application/json";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AutenticacaoService autenticacao;

    @BeforeEach
    void recusarCredenciais() {
        given(autenticacao.entrar(any(), any(), any())).willThrow(new BadCredentialsException("inválida"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aceitaCorpoNoLimiteERecusaAcimaDele(boolean comTamanhoInformado) throws Exception {
        enviar(pedido(comTamanhoInformado).content(corpo(TAMANHO_MAXIMO)).contentType(JSON))
                .andExpect(status().isUnauthorized());

        enviar(pedido(comTamanhoInformado).content(corpo(TAMANHO_MAXIMO + 1)).contentType(JSON))
                .andExpect(status().isContentTooLarge())
                .andExpect(content().string(containsString("O corpo da requisição é grande demais")))
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void recusaOutrosFormatosSemErroInterno() throws Exception {
        byte[] partes = "--x\r\nContent-Disposition: form-data; name=\"email\"\r\n\r\na\r\n--x--\r\n".getBytes();

        enviar(post(LOGIN).content(partes).contentType("multipart/form-data; boundary=x"))
                .andExpect(status().isUnsupportedMediaType());
        enviar(post(LOGIN).content("email=a&senha=b").contentType("application/x-www-form-urlencoded"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(autenticacao);
    }

    private ResultActions enviar(AbstractMockHttpServletRequestBuilder<?> pedido) throws Exception {
        return mvc.perform(pedido.header("Origin", "http://localhost:4200"));
    }

    private static AbstractMockHttpServletRequestBuilder<?> pedido(boolean comTamanhoInformado) {
        if (comTamanhoInformado) {
            return post(LOGIN);
        }
        return new PedidoSemTamanhoInformado(LOGIN);
    }

    private static byte[] corpo(int tamanho) {
        String json = "{\"email\": \"tamanho@loja.com\", \"senha\": \"senha-errada\"}";
        return (json + " ".repeat(tamanho - json.length())).getBytes();
    }
}
