package br.com.ananias.loja.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

class FiltroDeTamanhoDoCorpo extends OncePerRequestFilter {

    static final int TAMANHO_MAXIMO = 16 * 1024;

    private final RequestMatcher rotas;
    private final HandlerExceptionResolver erros;

    FiltroDeTamanhoDoCorpo(RequestMatcher rotas, HandlerExceptionResolver erros) {
        this.rotas = rotas;
        this.erros = erros;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !rotas.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadeia)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > TAMANHO_MAXIMO) {
            recusar(request, response);
            return;
        }
        byte[] corpo = request.getInputStream().readNBytes(TAMANHO_MAXIMO + 1);
        if (corpo.length > TAMANHO_MAXIMO) {
            recusar(request, response);
            return;
        }
        cadeia.doFilter(new RequisicaoComCorpoLido(request, corpo), response);
    }

    private void recusar(HttpServletRequest request, HttpServletResponse response) {
        ProblemDetail problema =
                ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, "O corpo da requisição é grande demais");
        erros.resolveException(
                request, response, null, new ErrorResponseException(HttpStatus.CONTENT_TOO_LARGE, problema, null));
    }

    private static final class RequisicaoComCorpoLido extends HttpServletRequestWrapper {

        private final ServletInputStream corpo;

        private RequisicaoComCorpoLido(HttpServletRequest request, byte[] corpo) {
            super(request);
            this.corpo = new CorpoLido(corpo);
        }

        @Override
        public ServletInputStream getInputStream() {
            return corpo;
        }

        @Override
        public BufferedReader getReader() {
            Charset charset = getCharacterEncoding() == null
                    ? StandardCharsets.UTF_8
                    : Charset.forName(getCharacterEncoding());
            return new BufferedReader(new InputStreamReader(corpo, charset));
        }
    }

    private static final class CorpoLido extends ServletInputStream {

        private final ByteArrayInputStream bytes;

        private CorpoLido(byte[] corpo) {
            this.bytes = new ByteArrayInputStream(corpo);
        }

        @Override
        public int read() {
            return bytes.read();
        }

        @Override
        public int read(byte[] destino, int inicio, int quantidade) {
            return bytes.read(destino, inicio, quantidade);
        }

        @Override
        public boolean isFinished() {
            return bytes.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener) {
            throw new UnsupportedOperationException();
        }
    }
}
