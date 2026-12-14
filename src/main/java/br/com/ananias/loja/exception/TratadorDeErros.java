package br.com.ananias.loja.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Duration;
import java.util.List;

@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Duration ESPERA_POR_VAGA = Duration.ofSeconds(1);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(EmailJaCadastradoException.class)
    ProblemDetail emailJaCadastrado(EmailJaCadastradoException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, erro.getMessage());
    }

    @ExceptionHandler(ArmazenamentoIndisponivelException.class)
    ProblemDetail armazenamentoIndisponivel(ArmazenamentoIndisponivelException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, erro.getMessage());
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
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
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

    private static ResponseEntity<ProblemDetail> tenteMaisTarde(
            HttpStatus status, RuntimeException erro, Duration espera) {
        long segundos = Math.max(1, espera.plusMillis(999).toSeconds());
        return ResponseEntity.status(status)
                .header(HttpHeaders.RETRY_AFTER, Long.toString(segundos))
                .body(ProblemDetail.forStatusAndDetail(status, erro.getMessage()));
    }

    record CampoInvalido(String campo, String mensagem) {

        static CampoInvalido de(FieldError erro) {
            return new CampoInvalido(erro.getField(), erro.getDefaultMessage());
        }
    }
}
