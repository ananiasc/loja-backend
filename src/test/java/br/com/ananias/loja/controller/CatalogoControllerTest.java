package br.com.ananias.loja.controller;

import br.com.ananias.loja.ProdutoDeTeste;
import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.OrdemProduto;
import br.com.ananias.loja.service.CatalogoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CatalogoController.class)
@TesteDeController
class CatalogoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogoService service;

    @Test
    void listaAsCategoriasNaOrdemDoServico() throws Exception {
        given(service.listarCategorias()).willReturn(List.of(
                new CategoriaResponse(2L, "Monitores", "monitores"),
                new CategoriaResponse(1L, "Periféricos", "perifericos")));

        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains("Monitores", "Periféricos")))
                .andExpect(jsonPath("$[*].slug", contains("monitores", "perifericos")));
    }

    @Test
    void devolveListaVaziaDeCategorias() throws Exception {
        given(service.listarCategorias()).willReturn(List.of());

        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void pesquisaComOsValoresPadrao() throws Exception {
        given(service.pesquisar("", "", OrdemProduto.NOME, 0, 20)).willReturn(pagina(
                PageRequest.of(0, 20), 2,
                new ProdutoDeTeste("Monitor", "1599.00").resposta(),
                new ProdutoDeTeste("Mouse 100%", "129.00").semEstoque().resposta()));

        mvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", contains("Monitor", "Mouse 100%")))
                .andExpect(jsonPath("$.content[*].disponivel", contains(true, false)))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0));
    }

    @Test
    void repassaBuscaCategoriaOrdemEPaginacao() throws Exception {
        given(service.pesquisar(" TECL ", "perifericos", OrdemProduto.MAIOR_PRECO, 1, 2)).willReturn(pagina(
                PageRequest.of(1, 2), 3, new ProdutoDeTeste("Teclado", "349.90").resposta()));

        mvc.perform(get("/api/produtos")
                        .param("busca", " TECL ")
                        .param("categoria", "perifericos")
                        .param("ordem", "MAIOR_PRECO")
                        .param("pagina", "1")
                        .param("tamanho", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", contains("Teclado")))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void repassaOsCuringasDaBuscaSemTratar() throws Exception {
        given(service.pesquisar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());

        mvc.perform(get("/api/produtos").param("busca", "%")).andExpect(status().isOk());

        verify(service).pesquisar("%", "", OrdemProduto.NOME, 0, 20);
    }

    @Test
    void devolvePaginaVaziaDeProdutos() throws Exception {
        given(service.pesquisar("", "", OrdemProduto.NOME, 0, 20)).willReturn(Page.empty(PageRequest.of(0, 20)));

        mvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void recusaParametrosInvalidos() throws Exception {
        mvc.perform(get("/api/produtos").param("tamanho", "1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("tamanho", "0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("pagina", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("pagina", "10001")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("ordem", "QUALQUER")).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void limitaOTamanhoDaBusca() throws Exception {
        given(service.pesquisar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());

        mvc.perform(get("/api/produtos").param("busca", "a".repeat(100))).andExpect(status().isOk());
        mvc.perform(get("/api/produtos").param("busca", "a".repeat(101))).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u0000", "a\u0000b", "\n", "\u001f", "\u007f", "\u0085"})
    void recusaCaracteresDeControle(String texto) throws Exception {
        mvc.perform(get("/api/produtos").param("busca", texto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/produtos").param("categoria", texto)).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void detalhaProduto() throws Exception {
        given(service.buscar(7L)).willReturn(new ProdutoDeTeste("Teclado", "349.90").id(7).resposta());

        mvc.perform(get("/api/produtos/{id}", 7))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.preco").value(349.90))
                .andExpect(jsonPath("$.categoria.slug").value("perifericos"))
                .andExpect(jsonPath("$.precoOriginal").value(nullValue()))
                .andExpect(jsonPath("$.percentualDesconto").value(nullValue()))
                .andExpect(jsonPath("$.nota").value(0.0))
                .andExpect(jsonPath("$.disponivel").value(true))
                .andExpect(jsonPath("$.imagem").value(nullValue()));
    }

    @Test
    void mostraPrecoOriginalDescontoNotaENomeDaImagem() throws Exception {
        given(service.pesquisar(any(), any(), any(), anyInt(), anyInt())).willReturn(pagina(
                PageRequest.of(0, 20), 1,
                new ProdutoDeTeste("Camisa com listras verticais", "212.00")
                        .precoOriginal("232.00")
                        .nota("5.0")
                        .imagemUrl("http://localhost:1/bucket-de-teste/vertical-striped-shirt.avif")
                        .resposta()));

        mvc.perform(get("/api/produtos").param("busca", "listras verticais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].precoOriginal").value(232.00))
                .andExpect(jsonPath("$.content[0].percentualDesconto").value(9))
                .andExpect(jsonPath("$.content[0].nota").value(5.0))
                .andExpect(jsonPath("$.content[0].imagem").value("vertical-striped-shirt.avif"))
                .andExpect(jsonPath("$.content[0].imagemUrl").doesNotExist());
    }

    @Test
    void naoEncontraProdutoInativoOuInexistente() throws Exception {
        given(service.buscar(0L)).willThrow(new RecursoNaoEncontradoException("Produto não encontrado"));

        mvc.perform(get("/api/produtos/{id}", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Produto não encontrado"));
    }

    @Test
    void naoEncontraProdutoDeCategoriaInativa() throws Exception {
        given(service.buscar(8L)).willThrow(new RecursoNaoEncontradoException("Produto não encontrado"));

        mvc.perform(get("/api/produtos/{id}", 8))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Produto não encontrado"));
    }

    @Test
    void liberaHeadNasRotasPublicasDoCatalogo() throws Exception {
        given(service.listarCategorias()).willReturn(List.of());
        given(service.pesquisar(any(), any(), any(), anyInt(), anyInt())).willReturn(Page.empty());
        given(service.buscar(1L)).willReturn(new ProdutoDeTeste("Teclado", "349.90").id(1).resposta());

        mvc.perform(head("/api/categorias")).andExpect(status().isOk());
        mvc.perform(head("/api/produtos")).andExpect(status().isOk());
        mvc.perform(head("/api/produtos/{id}", 1)).andExpect(status().isOk());
    }

    @Test
    void liberaSomenteLeituraNoCatalogo() throws Exception {
        mvc.perform(post("/api/produtos")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/categorias")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    private static Page<ProdutoResponse> pagina(PageRequest pedido, long total, ProdutoResponse... produtos) {
        return new PageImpl<>(List.of(produtos), pedido, total);
    }
}
