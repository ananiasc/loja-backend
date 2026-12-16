package br.com.ananias.loja.controller;

import br.com.ananias.loja.TesteDeController;
import br.com.ananias.loja.exception.ArmazenamentoIndisponivelException;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Imagem;
import br.com.ananias.loja.service.ImagemService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.core.exception.SdkClientException;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ImagemController.class)
@TesteDeController
class ImagemControllerTest {

    private static final String ROTA = "/imagens/{nome}";
    private static final String CACHE = "max-age=86400, public";
    private static final String POLITICA = "default-src 'none'; style-src 'unsafe-inline'; sandbox";
    private static final String ETAG = "\"etag-de-teste\"";
    private static final byte[] CONTEUDO = "conteudo-da-imagem".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ImagemService service;

    @ParameterizedTest
    @ValueSource(strings = {"image/avif", "image/webp", "image/png", "image/jpeg", "image/svg+xml"})
    void devolveAImagemComTipoECache(String tipo) throws Exception {
        given(service.buscar("foto.img")).willReturn(new Imagem(CONTEUDO, MediaType.valueOf(tipo), ETAG));

        mvc.perform(get(ROTA, "foto.img"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", tipo))
                .andExpect(header().string("Content-Security-Policy", POLITICA))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(CONTEUDO))
                .andExpect(header().longValue("Content-Length", CONTEUDO.length))
                .andExpect(header().string("ETag", ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
    }

    @Test
    void respondeHeadComOsMesmosCabecalhos() throws Exception {
        armazenarFoto();

        mvc.perform(head(ROTA, "foto.avif"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/avif"))
                .andExpect(header().longValue("Content-Length", CONTEUDO.length))
                .andExpect(header().string("ETag", ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
    }

    @Test
    void respondeNaoModificadoQuandoOEtagConfere() throws Exception {
        armazenarFoto();

        mvc.perform(get(ROTA, "foto.avif").header("If-None-Match", ETAG))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""))
                .andExpect(header().string("ETag", ETAG))
                .andExpect(header().string("Cache-Control", CACHE));
        mvc.perform(get(ROTA, "foto.avif").header("If-None-Match", "\"outro\""))
                .andExpect(status().isOk());
    }

    @Test
    void naoEncontraImagemSemGuardarEmCache() throws Exception {
        given(service.buscar("inexistente.avif"))
                .willThrow(new RecursoNaoEncontradoException("Imagem não encontrada"));

        mvc.perform(get(ROTA, "inexistente.avif").header("Accept", "image/avif"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.detail").value("Imagem não encontrada"));
    }

    @Test
    void aceitaArquivoNoTamanhoMaximo() throws Exception {
        given(service.buscar("no-limite.avif")).willReturn(
                new Imagem(new byte[ImagemService.TAMANHO_MAXIMO], MediaType.valueOf("image/avif"), ETAG));

        mvc.perform(get(ROTA, "no-limite.avif"))
                .andExpect(status().isOk())
                .andExpect(header().longValue("Content-Length", ImagemService.TAMANHO_MAXIMO));
    }

    @Test
    void mantemAPoliticaPropriaSemDuplicarCabecalhos() throws Exception {
        armazenarFoto();

        mvc.perform(get(ROTA, "foto.avif"))
                .andExpect(header().stringValues("Content-Security-Policy", POLITICA))
                .andExpect(header().stringValues("Referrer-Policy", "no-referrer"));
    }

    @Test
    void naoAceitaPasta() throws Exception {
        mvc.perform(get("/imagens/produtos/foto.avif")).andExpect(status().isNotFound());

        verifyNoInteractions(service);
    }

    @Test
    void informaIndisponibilidadeSemExporOArmazenamento() throws Exception {
        given(service.buscar("negada.avif")).willThrow(new ArmazenamentoIndisponivelException(
                SdkClientException.create("detalhe-interno bucket-de-teste localhost:9000")));

        mvc.perform(get(ROTA, "negada.avif"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.detail").value("Imagem indisponível no momento"))
                .andExpect(content().string(not(containsString("detalhe-interno"))))
                .andExpect(content().string(not(containsString("bucket-de-teste"))))
                .andExpect(content().string(not(containsString("localhost:"))));
    }

    @Test
    void liberaSomenteLeitura() throws Exception {
        mvc.perform(post(ROTA, "foto.avif")).andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    private void armazenarFoto() {
        given(service.buscar("foto.avif")).willReturn(new Imagem(CONTEUDO, MediaType.valueOf("image/avif"), ETAG));
    }
}
