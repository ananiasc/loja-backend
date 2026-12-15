package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeIntegracao;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
@Transactional
@Sql("/dados/loja.sql")
class HomepageControllerTest {

    private static final String PRODUTOS_DA_SECAO = "/api/secoes/{slug}/produtos";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory fabrica;

    @Test
    void listaSecoesNaOrdemDeExibicao() throws Exception {
        mvc.perform(get("/api/secoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug",
                        contains("new-arrivals", "top-selling", "dress-style", "happy-customers")))
                .andExpect(jsonPath("$[*].titulo",
                        contains("Novidades", "Mais vendidos", "Encontre seu estilo", "Clientes satisfeitos")))
                .andExpect(jsonPath("$[*].tipo", contains("PRODUTOS", "PRODUTOS", "ESTILOS", "AVALIACOES")));
    }

    @Test
    void respeitaAOrdemGravadaEOcultaSecaoInativa() throws Exception {
        jdbc.update("update secao set ordem = 0 where slug = 'happy-customers'");
        jdbc.update("update secao set ativa = false where slug = 'top-selling'");

        mvc.perform(get("/api/secoes"))
                .andExpect(jsonPath("$[*].slug", contains("happy-customers", "new-arrivals", "dress-style")));
    }

    @Test
    void listaProdutosDaSecaoComDescontoCalculado() throws Exception {
        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains(
                        "Camiseta com detalhes em faixa", "Calça jeans skinny", "Camisa xadrez", "Camiseta com mangas listradas")))
                .andExpect(jsonPath("$[*].percentualDesconto", contains(null, 8, null, 19)))
                .andExpect(jsonPath("$[*].nota", contains(4.5, 3.5, 4.5, 4.5)))
                .andExpect(jsonPath("$[1].preco").value(240.00))
                .andExpect(jsonPath("$[1].precoOriginal").value(260.00))
                .andExpect(jsonPath("$[1].disponivel").value(true))
                .andExpect(jsonPath("$[1].imagem").value("skinny-fit-jeans.avif"))
                .andExpect(jsonPath("$[1].categoria.slug").value("jeans"));
        mvc.perform(get(PRODUTOS_DA_SECAO, "top-selling"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains(
                        "Camisa com listras verticais", "Camiseta estampada Courage",
                        "Bermuda jeans de caimento solto", "Calça jeans skinny desbotada")))
                .andExpect(jsonPath("$[*].percentualDesconto", contains(9, null, null, null)));
    }

    @Test
    void respeitaAOrdemDosProdutosNaSecao() throws Exception {
        jdbc.update("""
                update secao_produto set ordem = 0
                where secao_id = (select id from secao where slug = 'new-arrivals')
                  and produto_id = (select id from produto where nome = 'Camisa xadrez')
                """);

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals").param("limite", "2"))
                .andExpect(jsonPath("$[*].nome", contains("Camisa xadrez", "Camiseta com detalhes em faixa")));
    }

    @Test
    void ocultaProdutoInativoDaSecao() throws Exception {
        jdbc.update("update produto set ativo = false where nome = 'Calça jeans skinny'");

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains(
                        "Camiseta com detalhes em faixa", "Camisa xadrez", "Camiseta com mangas listradas")));
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "4, 4", "20, 5"})
    void aceitaLimiteDentroDaFaixa(String limite, int quantidade) throws Exception {
        incluirQuintoProduto();

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals").param("limite", limite))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(quantidade));
    }

    @Test
    void usaQuatroComoLimitePadrao() throws Exception {
        incluirQuintoProduto();

        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "21", "abc"})
    void recusaLimiteInvalido(String limite) throws Exception {
        mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals").param("limite", limite))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"inexistente", "top-selling", "dress-style", "happy-customers"})
    void naoEncontraSecaoInexistenteInativaOuDeOutroTipo(String slug) throws Exception {
        jdbc.update("update secao set ativa = false where slug = 'top-selling'");

        mvc.perform(get(PRODUTOS_DA_SECAO, slug))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Seção não encontrada"));
    }

    @Test
    void recusaSlugComCaractereDeControle() throws Exception {
        mvc.perform(get(PRODUTOS_DA_SECAO, "new\u0001arrivals")).andExpect(status().isBadRequest());
        mvc.perform(get(PRODUTOS_DA_SECAO, "new\u0000arrivals")).andExpect(status().isBadRequest());
    }

    @Test
    void buscaSecaoEProdutosEmDuasConsultas() throws Exception {
        Statistics estatisticas = fabrica.unwrap(SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        try {
            estatisticas.clear();
            mvc.perform(get(PRODUTOS_DA_SECAO, "new-arrivals")).andExpect(status().isOk());
            assertThat(estatisticas.getPrepareStatementCount()).isEqualTo(2);
        } finally {
            estatisticas.setStatisticsEnabled(false);
        }
    }

    @Test
    void incluiOsCamposNovosNasRotasExistentes() throws Exception {
        mvc.perform(get("/api/produtos").param("busca", "listras verticais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].precoOriginal").value(232.00))
                .andExpect(jsonPath("$.content[0].percentualDesconto").value(9))
                .andExpect(jsonPath("$.content[0].nota").value(5.0))
                .andExpect(jsonPath("$.content[0].imagem").value("vertical-striped-shirt.avif"))
                .andExpect(jsonPath("$.content[0].imagemUrl").doesNotExist());
    }

    @Test
    void listaCategoriasEmPortugues() throws Exception {
        mvc.perform(get("/api/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains("Bermudas", "Calças jeans", "Camisas", "Camisetas")))
                .andExpect(jsonPath("$[*].slug", contains("shorts", "jeans", "shirts", "t-shirts")));
    }

    @Test
    void listaEstilosNaOrdemDeExibicao() throws Exception {
        mvc.perform(get("/api/estilos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", contains("Casual", "Social", "Festa", "Academia")))
                .andExpect(jsonPath("$[0].slug").value("casual"))
                .andExpect(jsonPath("$[0].imagem").value("casual.avif"));
    }

    @Test
    void listaAvaliacoes() throws Exception {
        mvc.perform(get("/api/avaliacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].autor", contains("Sarah M.", "Alex K.", "James L.", "Mooen")))
                .andExpect(jsonPath("$[*].nota", everyItem(is(5.0))))
                .andExpect(jsonPath("$[*].verificado", everyItem(is(true))))
                .andExpect(jsonPath("$[*].texto", everyItem(not(containsString("\"")))))
                .andExpect(jsonPath("$[*].texto", everyItem(not(containsString("”")))))
                .andExpect(jsonPath("$[0].texto", startsWith("Fiquei impressionada com a qualidade")))
                .andExpect(jsonPath("$[*].texto", everyItem(containsString("Shop.co"))));
    }

    @Test
    void mostraEstatisticasEMarcas() throws Exception {
        mvc.perform(get("/api/institucional"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estatisticas[*].valor", contains("200+", "2.000+", "30.000+")))
                .andExpect(jsonPath("$.estatisticas[*].rotulo", contains(
                        "Marcas internacionais", "Produtos de alta qualidade", "Clientes satisfeitos")))
                .andExpect(jsonPath("$.marcas[*].nome", contains("Versace", "Zara", "Gucci", "Prada", "Calvin Klein")))
                .andExpect(jsonPath("$.marcas[*].logo", contains(
                        "versace.svg", null, null,
                        "prada.svg", "calvin-klein.svg")));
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
            "/api/categorias", "/api/produtos", "/api/secoes", "/api/secoes/new-arrivals/produtos",
            "/api/estilos", "/api/avaliacoes", "/api/institucional"})
    void liberaHeadNasRotasPublicas(String caminho) throws Exception {
        mvc.perform(head(caminho)).andExpect(status().isOk());
    }

    @Test
    void liberaHeadNoProduto() throws Exception {
        Long id = jdbc.queryForObject("select min(id) from produto", Long.class);

        mvc.perform(head("/api/produtos/{id}", id)).andExpect(status().isOk());
    }

    @Test
    void exigeTokenNoHeadDeRotaPrivada() throws Exception {
        mvc.perform(head("/api/clientes/eu")).andExpect(status().isUnauthorized());
    }

    private void incluirQuintoProduto() {
        jdbc.update("""
                insert into secao_produto (secao_id, produto_id, ordem)
                values ((select id from secao where slug = 'new-arrivals'),
                        (select id from produto where nome = 'Calça jeans skinny desbotada'), 5)
                """);
    }
}
