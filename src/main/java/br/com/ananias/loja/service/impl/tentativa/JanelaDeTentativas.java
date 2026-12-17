package br.com.ananias.loja.service.impl.tentativa;

import br.com.ananias.loja.dto.RegraDeTentativas;
import br.com.ananias.loja.dto.ReservaDeTentativa;
import br.com.ananias.loja.exception.MuitasTentativasException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;

public class JanelaDeTentativas<C> {

    private final RegraDeTentativas regra;
    private final Clock relogio;
    private final LinkedHashMap<C, Tentativas> entradas = new LinkedHashMap<>(16, 0.75f, true);

    public JanelaDeTentativas(RegraDeTentativas regra, Clock relogio) {
        this.regra = regra;
        this.relogio = relogio;
    }

    public synchronized ReservaDeTentativa reservar(C chave) {
        Instant agora = relogio.instant();
        Instant inicioDaJanela = agora.minus(regra.getJanela());
        removerExpiradas(inicioDaJanela);

        Tentativas tentativas = entradas.computeIfAbsent(chave, nova -> new Tentativas());
        tentativas.registrarAcesso(agora);
        tentativas.descartarAte(inicioDaJanela);
        if (tentativas.quantidade() >= regra.getLimite()) {
            throw new MuitasTentativasException(Duration.between(inicioDaJanela, tentativas.momentoDaPrimeira()));
        }
        ReservaNaJanela reserva = new ReservaNaJanela(tentativas, agora);
        tentativas.adicionar(reserva);
        removerExcedente();
        return reserva;
    }

    public synchronized void devolver(ReservaDeTentativa reserva) {
        if (reserva instanceof ReservaNaJanela daJanela) {
            daJanela.getTentativas().remover(daJanela);
        }
    }

    public synchronized void limpar(C chave) {
        entradas.remove(chave);
    }

    public synchronized int quantidadeDeEntradas() {
        return entradas.size();
    }

    private void removerExpiradas(Instant inicioDaJanela) {
        Iterator<Tentativas> maisAntigas = entradas.values().iterator();
        while (maisAntigas.hasNext() && !maisAntigas.next().getUltimoAcesso().isAfter(inicioDaJanela)) {
            maisAntigas.remove();
        }
    }

    private void removerExcedente() {
        if (entradas.size() > regra.getMaximoDeEntradas()) {
            entradas.pollFirstEntry();
        }
    }
}
