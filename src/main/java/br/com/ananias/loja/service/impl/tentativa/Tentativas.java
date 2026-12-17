package br.com.ananias.loja.service.impl.tentativa;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

final class Tentativas {

    private final Deque<ReservaNaJanela> reservas = new ArrayDeque<>();
    private Instant ultimoAcesso;

    void registrarAcesso(Instant agora) {
        ultimoAcesso = agora;
    }

    Instant getUltimoAcesso() {
        return ultimoAcesso;
    }

    void descartarAte(Instant inicioDaJanela) {
        while (!reservas.isEmpty() && !reservas.getFirst().getMomento().isAfter(inicioDaJanela)) {
            reservas.removeFirst();
        }
    }

    int quantidade() {
        return reservas.size();
    }

    Instant momentoDaPrimeira() {
        return reservas.getFirst().getMomento();
    }

    void adicionar(ReservaNaJanela reserva) {
        reservas.addLast(reserva);
    }

    void remover(ReservaNaJanela reserva) {
        reservas.remove(reserva);
    }
}
