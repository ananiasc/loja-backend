package br.com.ananias.loja.exception;

public class ArmazenamentoIndisponivelException extends RuntimeException {

    public ArmazenamentoIndisponivelException(Throwable causa) {
        super("Imagem indisponível no momento", causa);
    }
}
