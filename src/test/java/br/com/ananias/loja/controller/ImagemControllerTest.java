package br.com.ananias.loja.controller;

import br.com.ananias.loja.ArmazenamentoFalso;
import br.com.ananias.loja.TesteDeIntegracao;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TesteDeIntegracao
class ImagemControllerTest {

    private static final String ROTA = "/imagens/{nome}";
    private static final String CACHE = "max-age=86400, public";
    private static final ArmazenamentoFalso ARMAZENAMENTO = new ArmazenamentoFalso();

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry propriedades) {
        propriedades.add("loja.imagens.endpoint", ARMAZENAMENTO::endpoint);
        propriedades.add("loja.imagens.bucket", () -> ArmazenamentoFalso.BUCKET);
        propriedades.add("spring.datasource.url",
                () -> "jdbc:h2:mem:imagens;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE");
    }

    @AfterAll
    static void encerrar() {
        ARMAZENAMENTO.close();
    }

    @ParameterizedTest
    @CsvSource({"foto.avif, image/avif", "marca.svg, image/svg+xml"})
    void devolveAImagemComTipoECache(String nome, String tipo) throws Exception {
        mvc.perform(get(ROTA, nome))
                .andExpect(status().isOk())
                .andExpect(content().contentType(tipo))
                .andExpect(content().bytes(ArmazenamentoFalso.CONTEUDO))
                .andExpect(header().longValue("Content-Length", ArmazenamentoFalso.CONTEUDO.length))
                .andExpect(header().string("ETag", ArmazenamentoFalso.ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
    }

    @Test
    void respondeHeadComOsMesmosCabecalhos() throws Exception {
        mvc.perform(head(ROTA, "foto.avif"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/avif"))
                .andExpect(header().longValue("Content-Length", ArmazenamentoFalso.CONTEUDO.length))
                .andExpect(header().string("ETag", ArmazenamentoFalso.ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
    }

    @Test
    void respondeNaoModificadoQuandoOEtagConfere() throws Exception {
        mvc.perform(get(ROTA, "foto.avif").header("If-None-Match", ArmazenamentoFalso.ETAG))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""))
                .andExpect(header().string("ETag", ArmazenamentoFalso.ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
        mvc.perform(get(ROTA, "foto.avif").header("If-None-Match", "\"outro\""))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"inexistente.avif", "Foto.avif", "foto", "foto_1.avif", "foto.min.avif", ".avif"})
    void naoEncontraNomeInexistenteOuInvalido(String nome) throws Exception {
        mvc.perform(get(ROTA, nome).header("Accept", "image/avif"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.detail").value("Imagem não encontrada"));
    }

    @Test
    void naoAceitaPasta() throws Exception {
        mvc.perform(get("/imagens/produtos/foto.avif")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"negada.avif", "sem-bucket.avif", "lenta.avif"})
    @Timeout(15)
    void informaIndisponibilidadeSemExporOArmazenamento(String nome) throws Exception {
        mvc.perform(get(ROTA, nome))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.detail").value("Imagem indisponível no momento"))
                .andExpect(content().string(not(containsString("detalhe-interno"))))
                .andExpect(content().string(not(containsString(ArmazenamentoFalso.BUCKET))))
                .andExpect(content().string(not(containsString("localhost:"))));
    }

    @Test
    void liberaSomenteLeitura() throws Exception {
        mvc.perform(post(ROTA, "foto.avif")).andExpect(status().isUnauthorized());
    }
}
