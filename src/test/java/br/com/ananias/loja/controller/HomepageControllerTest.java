package br.com.ananias.loja.controller;

import br.com.ananias.loja.ProdutoDeTeste;
import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.dto.EstiloResponse;
import br.com.ananias.loja.dto.SecaoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.TipoSecao;
import br.com.ananias.loja.service.ConteudoMockService;
import br.com.ananias.loja.service.HomepageService;
import br.com.ananias.loja.service.impl.ConteudoMockServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HomepageController.class)
@TesteDeController
class HomepageControllerTest {

    private static final String PRODUTOS_DA_SECAO = "/api/secoes/{slug}/produtos";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HomepageService homepage;

    @MockitoBean
    private ConteudoMockService conteudo;

    @Test
    void listaSecoesNaOrdemDoServico() throws Exception {
        given(homepage.listarSecoes()).willReturn(List.of(
                new SecaoResponse("new-arrivals", "Novidades", TipoSecao.PRODUTOS),
                new SecaoResponse("top-selling", "Mais vendidos", TipoSecao.PRODUTOS),
                new SecaoResponse("dress-style", "Encontre seu estilo", TipoSecao.ESTILOS),
                new SecaoResponse("happy-customers", "Clientes satisfeitos", TipoSecao.AVALIACOES)));

        mvc.perform(get("/api/secoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug",
                        contains("new-arrivals", "top-selling", "dress-style", "happy-customers")))
                .andExpect(jsonPath("$[*].titulo",
                        contains("Novidades", "Mais vendidos", "Encontre seu estilo", "Clientes satisfeitos")))
                .andExpect(jsonPath("$[*].tipo", contains("PRODUTOS", "PRODUTOS", "ESTILOS", "AVALIACOES")));
    }

    @Test
    void devolveListasVaziasDaHomepage() throws Exception {
        given(homepage.listarSecoes()).willReturn(List.of());
        given(homepage.listarEstilos()).willReturn(List.of());

        mvc.perform(get("/api/secoes")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        mvc.perform(get("/api/estilos")).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void listaProdutosDaSecaoComLimitePadraoEDesconto() throws Exception {
        given(homepage.listarProdutos("new-arrivals", 4)).willReturn(List.of(
                new ProdutoDeTeste("Camiseta com detalhes em faixa", "120.00").nota("4.5").resposta(),
                new ProdutoDeTeste("Calça jeans skinny", "240.00")
                        .precoOriginal("260.00")
                        .nota("3.5")
                        .imagemUrl("http://localhost:1/bucket-de-teste/skinny-fit-jeans.avif")
                        .categoria("Calças jeans", "jeans")
                        .resposta()));

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains("Camiseta com detalhes em faixa", "Calça jeans skinny")))
                .andExpect(jsonPath("$[*].percentualDesconto", contains(null, 8)))
                .andExpect(jsonPath("$[*].nota", contains(4.5, 3.5)))
                .andExpect(jsonPath("$[1].preco").value(240.00))
                .andExpect(jsonPath("$[1].precoOriginal").value(260.00))
                .andExpect(jsonPath("$[1].disponivel").value(true))
                .andExpect(jsonPath("$[1].imagem").value("skinny-fit-jeans.avif"))
                .andExpect(jsonPath("$[1].categoria.slug").value("jeans"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 20})
    void aceitaLimiteDentroDaFaixa(int limite) throws Exception {
        given(homepage.listarProdutos("new-arrivals", limite)).willReturn(List.of());

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals").param("limite", String.valueOf(limite)))
                .andExpect(status().isOk());

        verify(homepage).listarProdutos("new-arrivals", limite);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "21", "abc"})
    void recusaLimiteInvalido(String limite) throws Exception {
        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals").param("limite", limite))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(homepage);
    }

    @Test
    void naoEncontraSecaoInexistenteInativaOuDeOutroTipo() throws Exception {
        given(homepage.listarProdutos(anyString(), anyInt()))
                .willThrow(new RecursoNaoEncontradoException("Seção não encontrada"));

        mvc.perform(get(PRODUTOS_DA_SECAO, "dress-style"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Seção não encontrada"));
    }

    @Test
    void recusaSlugComCaractereDeControle() throws Exception {
        mvc.perform(get(PRODUTOS_DA_SECAO, "new\u0001arrivals")).andExpect(status().isBadRequest());
        mvc.perform(get(PRODUTOS_DA_SECAO, "new\u0000arrivals")).andExpect(status().isBadRequest());

        verifyNoInteractions(homepage);
    }

    @Test
    void listaEstilosNaOrdemDoServico() throws Exception {
        given(homepage.listarEstilos()).willReturn(List.of(
                new EstiloResponse("Casual", "casual", "casual.avif"),
                new EstiloResponse("Social", "formal", "formal.avif"),
                new EstiloResponse("Festa", "party", "party.avif"),
                new EstiloResponse("Academia", "gym", "gym.avif")));

        mvc.perform(get("/api/estilos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains("Casual", "Social", "Festa", "Academia")))
                .andExpect(jsonPath("$[0].slug").value("casual"))
                .andExpect(jsonPath("$[0].imagem").value("casual.avif"));
    }

    @Test
    void listaAvaliacoes() throws Exception {
        given(conteudo.listarAvaliacoes()).willReturn(new ConteudoMockServiceImpl().listarAvaliacoes());

        mvc.perform(get("/api/avaliacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].autor", contains("Sarah M.", "Alex K.", "James L.", "Mooen")))
                .andExpect(jsonPath("$[*].nota", everyItem(is(5.0))))
                .andExpect(jsonPath("$[*].verificado", everyItem(is(true))));
    }

    @Test
    void mostraEstatisticasEMarcas() throws Exception {
        given(conteudo.buscarInstitucional()).willReturn(new ConteudoMockServiceImpl().buscarInstitucional());

        mvc.perform(get("/api/institucional"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estatisticas[*].valor", contains("200+", "2.000+", "30.000+")))
                .andExpect(jsonPath("$.marcas[*].nome", contains("Versace", "Zara", "Gucci", "Prada", "Calvin Klein")))
                .andExpect(jsonPath("$.marcas[*].logo", contains(
                        "versace.svg", null, null, "prada.svg", "calvin-klein.svg")));
    }

    @Test
    void liberaSomenteLeituraNasRotasDaHomepage() throws Exception {
        mvc.perform(post("/api/secoes")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/estilos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/secoes/new-arrivals")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/clientes/eu")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/secoes", "/api/secoes/new-arrivals/produtos", "/api/estilos", "/api/avaliacoes", "/api/institucional"})
    void liberaHeadNasRotasPublicas(String caminho) throws Exception {
        given(homepage.listarProdutos("new-arrivals", 4)).willReturn(List.of());
        given(conteudo.buscarInstitucional()).willReturn(new ConteudoMockServiceImpl().buscarInstitucional());

        mvc.perform(head(caminho)).andExpect(status().isOk());
    }

    @Test
    void exigeTokenNoHeadDeRotaPrivada() throws Exception {
        mvc.perform(head("/api/clientes/eu")).andExpect(status().isUnauthorized());
    }

    @Test
    void usaOsCabecalhosDeSegurancaDaApi() throws Exception {
        given(homepage.listarEstilos()).willReturn(List.of());

        mvc.perform(get("/api/estilos"))
                .andExpect(header().stringValues(
                        "Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().stringValues("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
