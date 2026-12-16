package br.com.ananias.loja.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Duration;
import java.util.List;

@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);
    private static final Duration ESPERA_POR_VAGA = Duration.ofSeconds(1);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException erro) {
        return problema(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(EmailJaCadastradoException.class)
    ProblemDetail emailJaCadastrado(EmailJaCadastradoException erro) {
        return problema(HttpStatus.CONFLICT, erro.getMessage());
    }

    @ExceptionHandler(ArmazenamentoIndisponivelException.class)
    ProblemDetail armazenamentoIndisponivel(ArmazenamentoIndisponivelException erro) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, erro.getMessage());
    }

    @ExceptionHandler(MuitasTentativasException.class)
    ResponseEntity<ProblemDetail> muitasTentativas(MuitasTentativasException erro) {
        return tenteMaisTarde(HttpStatus.TOO_MANY_REQUESTS, erro, erro.getEspera());
    }

    @ExceptionHandler(SemVagaException.class)
    ResponseEntity<ProblemDetail> semVaga(SemVagaException erro) {
        return tenteMaisTarde(HttpStatus.SERVICE_UNAVAILABLE, erro, ESPERA_POR_VAGA);
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credenciaisInvalidas(BadCredentialsException erro) {
        return problema(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail erroInesperado(Exception erro) throws Exception {
        if (erro instanceof AuthenticationException || erro instanceof AccessDeniedException) {
            throw erro;
        }
        LOG.error("Erro inesperado ao atender a requisição", erro);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, detalhePadrao(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException erro, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<CampoInvalido> campos = erro.getBindingResult().getFieldErrors().stream()
                .map(CampoInvalido::de)
                .toList();
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "Há campos inválidos");
        problema.setProperty("campos", campos);
        return handleExceptionInternal(erro, problema, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception erro, Object corpo, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> resposta = super.handleExceptionInternal(erro, corpo, headers, status, request);
        if (resposta != null && resposta.getBody() instanceof ProblemDetail problema) {
            problema.setTitle(titulo(resposta.getStatusCode()));
            problema.setDetail(detalhe(erro, resposta.getStatusCode(), problema.getDetail()));
        }
        return resposta;
    }

    static ProblemDetail problema(HttpStatusCode status, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo(status));
        return problema;
    }

    static String titulo(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requisição inválida";
            case 401 -> "Não autorizado";
            case 403 -> "Acesso negado";
            case 404 -> "Não encontrado";
            case 405 -> "Método não permitido";
            case 406 -> "Formato não aceito";
            case 409 -> "Conflito";
            case 413 -> "Conteúdo grande demais";
            case 415 -> "Tipo de conteúdo não suportado";
            case 429 -> "Muitas tentativas";
            case 500 -> "Erro interno";
            case 503 -> "Serviço indisponível";
            default -> tituloGenerico(status);
        };
    }

    private static String tituloGenerico(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return "Erro no servidor";
        }
        return "Erro na requisição";
    }

    private static String detalhe(Exception erro, HttpStatusCode status, String atual) {
        return switch (erro) {
            case MethodArgumentNotValidException ignorado -> atual;
            case HttpRequestMethodNotSupportedException ignorado -> "Método não permitido nesta rota";
            case HttpMediaTypeNotSupportedException ignorado -> "Tipo de conteúdo não suportado";
            case HttpMediaTypeNotAcceptableException ignorado -> "Formato de resposta não disponível";
            case MissingServletRequestParameterException faltante ->
                    "Informe o parâmetro " + faltante.getParameterName();
            case HandlerMethodValidationException ignorado -> "Há parâmetros inválidos";
            case MethodValidationException ignorado -> "Há parâmetros inválidos";
            case NoHandlerFoundException ignorado -> "Recurso não encontrado";
            case NoResourceFoundException ignorado -> "Recurso não encontrado";
            case MaxUploadSizeExceededException ignorado -> "O corpo da requisição é grande demais";
            case TypeMismatchException invalido when invalido.getPropertyName() != null ->
                    "Valor inválido para o parâmetro " + invalido.getPropertyName();
            case TypeMismatchException ignorado -> "Valor inválido";
            case HttpMessageNotReadableException ignorado -> "Não foi possível ler o corpo da requisição";
            case ErrorResponseException proprio when proprio.getClass() == ErrorResponseException.class -> atual;
            default -> detalhePadrao(status);
        };
    }

    private static String detalhePadrao(HttpStatusCode status) {
        return switch (status.value()) {
            case 500 -> "Erro interno. Tente novamente mais tarde";
            case 503 -> "Serviço indisponível no momento";
            default -> titulo(status);
        };
    }

    private static ResponseEntity<ProblemDetail> tenteMaisTarde(
            HttpStatus status, RuntimeException erro, Duration espera) {
        long segundos = Math.max(1, espera.plusMillis(999).toSeconds());
        return ResponseEntity.status(status)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(segundos))
                .body(problema(status, erro.getMessage()));
    }

    record CampoInvalido(String campo, String mensagem) {

        static CampoInvalido de(FieldError erro) {
            return new CampoInvalido(erro.getField(), erro.getDefaultMessage());
        }
    }
}
