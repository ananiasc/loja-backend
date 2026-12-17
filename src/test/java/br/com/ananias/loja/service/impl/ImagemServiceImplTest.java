package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.ImagensProperties;
import br.com.ananias.loja.exception.ArmazenamentoIndisponivelException;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Imagem;
import br.com.ananias.loja.service.ImagemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ImagemServiceImplTest {

    private static final String BUCKET = "bucket-de-teste";
    private static final String ETAG = "\"etag-de-teste\"";
    private static final byte[] CONTEUDO = "conteudo-da-imagem".getBytes(StandardCharsets.UTF_8);

    @Mock
    private S3Client s3;

    private final AtomicBoolean abortado = new AtomicBoolean();

    private ImagemServiceImpl service;

    @BeforeEach
    void preparar() {
        ImagensProperties propriedades = mock(ImagensProperties.class);
        given(propriedades.bucket()).willReturn(BUCKET);
        service = new ImagemServiceImpl(s3, propriedades);
    }

    @ParameterizedTest
    @CsvSource({
            "image/avif, image/avif", "image/webp, image/webp", "image/png, image/png", "image/jpeg, image/jpeg",
            "image/svg+xml, image/svg+xml", "IMAGE/PNG; charset=utf-8, image/png"})
    void devolveConteudoTipoEEtagDoArmazenamento(String recebido, String esperado) {
        armazenar(recebido, CONTEUDO, (long) CONTEUDO.length);

        Imagem imagem = service.buscar("foto.avif");

        assertThat(imagem.conteudo()).isEqualTo(CONTEUDO);
        assertThat(imagem.tipo()).isEqualTo(MediaType.valueOf(esperado));
        assertThat(imagem.etag()).isEqualTo(ETAG);
    }

    @Test
    void buscaONomePedidoNoBucketConfigurado() {
        armazenar("image/avif", CONTEUDO, (long) CONTEUDO.length);

        service.buscar("foto.avif");

        GetObjectRequest pedido = pedidoFeito();
        assertThat(pedido.bucket()).isEqualTo(BUCKET);
        assertThat(pedido.key()).isEqualTo("foto.avif");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"text/html", "image/gif", "image/*", "imagem"})
    void recusaTipoNaoPermitidoSemLerOCorpo(String tipo) {
        armazenar(tipo, CONTEUDO, (long) CONTEUDO.length);

        assertNaoEncontrada("foto.avif");
        assertThat(abortado).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Foto.avif", "foto", "foto_1.avif", "foto.min.avif", ".avif", "../foto.avif"})
    void recusaNomeInvalidoSemConsultarOArmazenamento(String nome) {
        assertNaoEncontrada(nome);

        verifyNoInteractions(s3);
    }

    @Test
    void naoEncontraChaveInexistente() {
        given(s3.getObject(ArgumentMatchers.<Consumer<GetObjectRequest.Builder>>any(), transformador()))
                .willThrow(NoSuchKeyException.builder().message("NoSuchKey").build());

        assertNaoEncontrada("inexistente.avif");
    }

    @Test
    void aceitaArquivoNoTamanhoMaximo() {
        armazenar("image/avif", new byte[ImagemService.TAMANHO_MAXIMO], (long) ImagemService.TAMANHO_MAXIMO);

        assertThat(service.buscar("no-limite.avif").conteudo()).hasSize(ImagemService.TAMANHO_MAXIMO);
    }

    @Test
    void recusaTamanhoInformadoAcimaDoMaximoSemLerOCorpo() {
        armazenar("image/avif", CONTEUDO, ImagemService.TAMANHO_MAXIMO + 1L);

        assertNaoEncontrada("grande-sem-corpo.avif");
        assertThat(abortado).isTrue();
    }

    @Test
    void recusaCorpoAcimaDoMaximoSemTamanhoInformado() {
        armazenar("image/avif", new byte[ImagemService.TAMANHO_MAXIMO + 1], null);

        assertNaoEncontrada("grande-sem-tamanho.avif");
        assertThat(abortado).isTrue();
    }

    @Test
    void informaIndisponibilidadeQuandoOArmazenamentoNegaOAcesso() {
        assertIndisponivel(S3Exception.builder().statusCode(403).message("AccessDenied").build());
    }

    @Test
    void informaIndisponibilidadeQuandoOBucketNaoExiste() {
        assertIndisponivel(S3Exception.builder().statusCode(404).message("NoSuchBucket").build());
    }

    @Test
    void informaIndisponibilidadeQuandoOArmazenamentoNaoResponde() {
        assertIndisponivel(SdkClientException.create("tempo esgotado"));
    }

    private void armazenar(String tipo, byte[] conteudo, Long tamanhoInformado) {
        GetObjectResponse resposta = GetObjectResponse.builder()
                .contentType(tipo)
                .contentLength(tamanhoInformado)
                .eTag(ETAG)
                .build();
        given(s3.getObject(ArgumentMatchers.<Consumer<GetObjectRequest.Builder>>any(), transformador()))
                .willAnswer(chamada -> {
                    ResponseTransformer<GetObjectResponse, Optional<Imagem>> leitor = chamada.getArgument(1);
                    AbortableInputStream corpo =
                            AbortableInputStream.create(new ByteArrayInputStream(conteudo), () -> abortado.set(true));
                    return leitor.transform(resposta, corpo);
                });
    }

    private GetObjectRequest pedidoFeito() {
        ArgumentCaptor<Consumer<GetObjectRequest.Builder>> configuracao = ArgumentCaptor.captor();
        verify(s3).getObject(configuracao.capture(), transformador());
        GetObjectRequest.Builder pedido = GetObjectRequest.builder();
        configuracao.getValue().accept(pedido);
        return pedido.build();
    }

    private static ResponseTransformer<GetObjectResponse, Optional<Imagem>> transformador() {
        return ArgumentMatchers.any();
    }

    private void assertNaoEncontrada(String nome) {
        assertThatThrownBy(() -> service.buscar(nome))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Imagem não encontrada");
    }

    private void assertIndisponivel(SdkException erro) {
        given(s3.getObject(ArgumentMatchers.<Consumer<GetObjectRequest.Builder>>any(), transformador()))
                .willThrow(erro);

        assertThatThrownBy(() -> service.buscar("foto.avif"))
                .isInstanceOf(ArmazenamentoIndisponivelException.class)
                .hasMessage("Imagem indisponível no momento");
    }
}
