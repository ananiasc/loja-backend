package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.ImagensProperties;
import br.com.ananias.loja.exception.ArmazenamentoIndisponivelException;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Imagem;
import br.com.ananias.loja.service.ImagemService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class ImagemServiceImpl implements ImagemService {

    private static final List<MediaType> TIPOS_PERMITIDOS = List.of(
            MediaType.valueOf("image/avif"),
            MediaType.valueOf("image/webp"),
            MediaType.IMAGE_PNG,
            MediaType.IMAGE_JPEG,
            MediaType.valueOf("image/svg+xml"));
    private static final Logger LOG = LoggerFactory.getLogger(ImagemServiceImpl.class);
    private static final Pattern NOME_VALIDO = Pattern.compile("[a-z0-9-]{1,200}\\.[a-z0-9]{1,10}");

    private final S3Client s3;
    private final String bucket;

    public ImagemServiceImpl(S3Client s3, ImagensProperties propriedades) {
        this.s3 = s3;
        this.bucket = propriedades.bucket();
    }

    @Override
    public Imagem buscar(String nome) {
        if (!NOME_VALIDO.matcher(nome).matches()) {
            throw naoEncontrada();
        }
        try {
            Optional<Imagem> imagem = s3.getObject(
                    requisicao -> requisicao.bucket(bucket).key(nome),
                    (resposta, corpo) -> ler(nome, resposta, corpo));
            return imagem.orElseThrow(ImagemServiceImpl::naoEncontrada);
        } catch (NoSuchKeyException erro) {
            throw naoEncontrada();
        } catch (SdkException erro) {
            LOG.warn("Falha ao buscar a imagem {} no armazenamento: {}", nome, erro.getMessage());
            throw new ArmazenamentoIndisponivelException(erro);
        }
    }

    private static Optional<Imagem> ler(String nome, GetObjectResponse resposta, AbortableInputStream corpo)
            throws IOException {
        Optional<MediaType> tipo = tipoPermitido(resposta.contentType());
        if (tipo.isEmpty()) {
            LOG.warn("Imagem {} recusada: tipo {} não permitido", nome, resposta.contentType());
            corpo.abort();
            return Optional.empty();
        }
        if (resposta.contentLength() != null && resposta.contentLength() > TAMANHO_MAXIMO) {
            return recusarPeloTamanho(nome, corpo);
        }
        byte[] conteudo = corpo.readNBytes(TAMANHO_MAXIMO + 1);
        if (conteudo.length > TAMANHO_MAXIMO) {
            return recusarPeloTamanho(nome, corpo);
        }
        return Optional.of(new Imagem(conteudo, tipo.get(), resposta.eTag()));
    }

    private static Optional<Imagem> recusarPeloTamanho(String nome, AbortableInputStream corpo) {
        LOG.warn("Imagem {} recusada: maior que {} bytes", nome, TAMANHO_MAXIMO);
        corpo.abort();
        return Optional.empty();
    }

    private static Optional<MediaType> tipoPermitido(String recebido) {
        if (recebido == null) {
            return Optional.empty();
        }
        try {
            MediaType tipo = MediaType.parseMediaType(recebido);
            return TIPOS_PERMITIDOS.stream().filter(tipo::equalsTypeAndSubtype).findFirst();
        } catch (InvalidMediaTypeException erro) {
            return Optional.empty();
        }
    }

    private static RecursoNaoEncontradoException naoEncontrada() {
        return new RecursoNaoEncontradoException("Imagem não encontrada");
    }
}
