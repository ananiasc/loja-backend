package br.com.ananias.loja.service.impl.tentativa;

import br.com.ananias.loja.dto.ReservaDeTentativa;

import java.time.Instant;

final class ReservaNaJanela implements ReservaDeTentativa {

    private final Tentativas tentativas;
    private final Instant momento;

    ReservaNaJanela(Tentativas tentativas, Instant momento) {
        this.tentativas = tentativas;
        this.momento = momento;
    }

    Tentativas getTentativas() {
        return tentativas;
    }

    Instant getMomento() {
        return momento;
    }
}
