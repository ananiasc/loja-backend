package br.com.ananias.loja.service;

import br.com.ananias.loja.config.ImagensProperties;
import br.com.ananias.loja.exception.ArmazenamentoIndisponivelException;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Imagem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.util.regex.Pattern;

@Service
public class ImagemService {

    private static final Logger LOG = LoggerFactory.getLogger(ImagemService.class);
    private static final Pattern NOME_VALIDO = Pattern.compile("[a-z0-9-]{1,200}\\.[a-z0-9]{1,10}");

    private final S3Client s3;
    private final String bucket;

    public ImagemService(S3Client s3, ImagensProperties propriedades) {
        this.s3 = s3;
        this.bucket = propriedades.bucket();
    }

    public Imagem buscar(String nome) {
        if (!NOME_VALIDO.matcher(nome).matches()) {
            throw naoEncontrada();
        }
        try {
            ResponseBytes<GetObjectResponse> objeto =
                    s3.getObjectAsBytes(requisicao -> requisicao.bucket(bucket).key(nome));
            return new Imagem(
                    objeto.asByteArrayUnsafe(), objeto.response().contentType(), objeto.response().eTag());
        } catch (NoSuchKeyException erro) {
            throw naoEncontrada();
        } catch (SdkException erro) {
            LOG.warn("Falha ao buscar a imagem {} no armazenamento: {}", nome, erro.getMessage());
            throw new ArmazenamentoIndisponivelException(erro);
        }
    }

    private static RecursoNaoEncontradoException naoEncontrada() {
        return new RecursoNaoEncontradoException("Imagem não encontrada");
    }
}
