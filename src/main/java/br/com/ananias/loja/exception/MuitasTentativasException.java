package br.com.ananias.loja.exception;

import java.time.Duration;

public class MuitasTentativasException extends RuntimeException {

    private final Duration espera;

    public MuitasTentativasException(Duration espera) {
        super("Muitas tentativas. Tente novamente mais tarde");
        this.espera = espera;
    }

    public Duration getEspera() {
        return espera;
    }
}
