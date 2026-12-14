package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeIntegracao;
import br.com.ananias.loja.model.Categoria;
import br.com.ananias.loja.model.Produto;
import br.com.ananias.loja.repository.CategoriaRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
@Transactional
class CatalogoControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ProdutoRepository produtos;

    @Autowired
    private CategoriaRepository categorias;

    @Autowired
    private JdbcTemplate jdbc;

    private Produto teclado;
    private Produto inativo;

    @BeforeEach
    void prepararCatalogo() {
        jdbc.update("delete from secao_produto");
        produtos.deleteAllInBatch();
        categorias.deleteAllInBatch();

        Categoria perifericos = categorias.save(new Categoria("Periféricos", "perifericos"));
        Categoria monitores = categorias.save(new Categoria("Monitores", "monitores"));

        teclado = produtos.save(produto("Teclado", "349.90", 12, perifericos));
        produtos.save(produto("Mouse 100%", "129.00", 0, perifericos));
        produtos.save(produto("Monitor", "1599.00", 5, monitores));

        inativo = produto("Webcam", "199.00", 3, perifericos);
        inativo.desativar();
        inativo = produtos.save(inativo);
    }

    @Test
    void listaCategoriasEmOrdemAlfabetica() throws Exception {
        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug", contains("monitores", "perifericos")));
    }

    @Test
    void listaSomenteProdutosAtivos() throws Exception {
        mvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", contains("Monitor", "Mouse 100%", "Teclado")))
                .andExpect(jsonPath("$.content[*].disponivel", contains(true, false, true)))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void filtraPorCategoriaEOrdenaPorPreco() throws Exception {
        mvc.perform(get("/api/produtos").param("categoria", "perifericos").param("ordem", "MAIOR_PRECO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", contains("Teclado", "Mouse 100%")));
    }

    @Test
    void buscaPorParteDoNomeSemTratarCuringas() throws Exception {
        mvc.perform(get("/api/produtos").param("busca", "TECL"))
                .andExpect(jsonPath("$.content[*].nome", contains("Teclado")));
        mvc.perform(get("/api/produtos").param("busca", "%"))
                .andExpect(jsonPath("$.content[*].nome", contains("Mouse 100%")));
    }

    @Test
    void paginaOsResultados() throws Exception {
        mvc.perform(get("/api/produtos").param("pagina", "1").param("tamanho", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", contains("Teclado")))
                .andExpect(jsonPath("$.page.totalPages").value(2));
    }

    @Test
    void recusaParametrosInvalidos() throws Exception {
        mvc.perform(get("/api/produtos").param("tamanho", "1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("pagina", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/produtos").param("ordem", "QUALQUER")).andExpect(status().isBadRequest());
    }

    @Test
    void limitaOTamanhoDaBusca() throws Exception {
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
    }

    @Test
    void detalhaProdutoAtivo() throws Exception {
        mvc.perform(get("/api/produtos/{id}", teclado.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(349.90))
                .andExpect(jsonPath("$.categoria.slug").value("perifericos"))
                .andExpect(jsonPath("$.precoOriginal").value(nullValue()))
                .andExpect(jsonPath("$.percentualDesconto").value(nullValue()))
                .andExpect(jsonPath("$.nota").value(0.0))
                .andExpect(jsonPath("$.imagem").value(nullValue()));
    }

    @Test
    void naoEncontraProdutoInativoOuInexistente() throws Exception {
        mvc.perform(get("/api/produtos/{id}", inativo.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/produtos/{id}", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Produto não encontrado"));
    }

    private Produto produto(String nome, String preco, int estoque, Categoria categoria) {
        return new Produto(nome, "Descrição de " + nome, new BigDecimal(preco), estoque, categoria);
    }
}
