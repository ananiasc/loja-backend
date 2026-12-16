package br.com.ananias.loja.exception;

public class SemVagaException extends RuntimeException {

    public SemVagaException() {
        super("Serviço ocupado. Tente novamente em instantes");
    }
}
