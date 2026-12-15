package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
class BancoVazioTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migracoesCriamSoAEstrutura() {
        assertThat(jdbc.queryForObject("""
                select (select count(*) from categoria) + (select count(*) from produto)
                     + (select count(*) from secao) + (select count(*) from secao_produto)
                     + (select count(*) from estilo)
                """, Long.class)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/categorias", "/api/secoes", "/api/estilos"})
    void devolveListaVazia(String caminho) throws Exception {
        mvc.perform(get(caminho))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    @Test
    void devolvePaginaVaziaDeProdutos() throws Exception {
        mvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void informaSecaoInexistenteSemErroInterno() throws Exception {
        mvc.perform(get("/api/secoes/new-arrivals/produtos"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Seção não encontrada"));
        mvc.perform(get("/api/produtos/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Produto não encontrado"));
    }

    @Test
    void mantemOConteudoFixoDaHomepage() throws Exception {
        mvc.perform(get("/api/avaliacoes")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/institucional")).andExpect(status().isOk());
    }
}
