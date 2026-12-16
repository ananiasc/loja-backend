package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.service.AutenticacaoService;
import br.com.ananias.loja.service.CatalogoService;
import br.com.ananias.loja.service.ConteudoMockService;
import br.com.ananias.loja.service.HomepageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CatalogoController.class, HomepageController.class, AutenticacaoController.class})
@TesteDeController
class MensagensDeErroTest {

    private static final String LOGIN = "/api/autenticacao/login";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogoService catalogo;

    @MockitoBean
    private HomepageService homepage;

    @MockitoBean
    private ConteudoMockService conteudo;

    @MockitoBean
    private AutenticacaoService autenticacao;

    @Test
    void traduzValorDeTipoErrado() throws Exception {
        mvc.perform(get("/api/produtos").param("pagina", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro pagina"));
        mvc.perform(get("/api/produtos/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro id"));
    }

    @Test
    void traduzParametroForaDaFaixa() throws Exception {
        mvc.perform(get("/api/produtos").param("tamanho", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.detail").value("Há parâmetros inválidos"));
    }

    @Test
    void traduzCorpoIlegivel() throws Exception {
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.detail").value("Não foi possível ler o corpo da requisição"));
    }

    @Test
    void traduzTipoDeConteudoNaoSuportado() throws Exception {
        mvc.perform(post(LOGIN).contentType(MediaType.TEXT_PLAIN).content("texto"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.title").value("Tipo de conteúdo não suportado"))
                .andExpect(jsonPath("$.detail").value("Tipo de conteúdo não suportado"));
    }

    @Test
    void mantemCamposInvalidosComTituloEmPortugues() throws Exception {
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.detail").value("Há campos inválidos"))
                .andExpect(jsonPath("$.campos").isArray());
    }

    @Test
    void daTituloEmPortuguesAosErrosDaLoja() throws Exception {
        given(catalogo.buscar(999999L)).willThrow(new RecursoNaoEncontradoException("Produto não encontrado"));

        mvc.perform(get("/api/produtos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Produto não encontrado"));
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("x".repeat(17 * 1024)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.title").value("Conteúdo grande demais"))
                .andExpect(jsonPath("$.detail").value("O corpo da requisição é grande demais"));
    }

    @Test
    void respondeErroInesperadoEmPortugues() throws Exception {
        given(conteudo.listarAvaliacoes()).willThrow(new IllegalStateException("falha interna"));

        mvc.perform(get("/api/avaliacoes"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Erro interno"))
                .andExpect(jsonPath("$.detail").value("Erro interno. Tente novamente mais tarde"));
    }
}
