package br.com.ananias.loja.service;

import br.com.ananias.loja.RelogioDeTeste;
import br.com.ananias.loja.exception.MuitasTentativasException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ContadorDeTentativasTest {

    private static final Duration JANELA = Duration.ofMinutes(15);

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final ContadorDeTentativas<String> contador = new ContadorDeTentativas<>(3, JANELA, 3, relogio);

    @Test
    void recusaAcimaDoLimiteEInformaAEspera() {
        contador.reservar("a");
        relogio.avancar(Duration.ofMinutes(5));
        contador.reservar("a");
        contador.reservar("a");

        MuitasTentativasException erro =
                catchThrowableOfType(MuitasTentativasException.class, () -> contador.reservar("a"));

        assertThat(erro.getEspera()).isEqualTo(Duration.ofMinutes(10));
        assertThatCode(() -> contador.reservar("b")).doesNotThrowAnyException();
    }

    @Test
    void liberaUmaTentativaPorVezConformeAJanelaDesliza() {
        contador.reservar("a");
        relogio.avancar(Duration.ofMinutes(14));
        contador.reservar("a");
        contador.reservar("a");

        relogio.avancar(Duration.ofSeconds(59));
        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);

        relogio.avancar(Duration.ofSeconds(1));
        contador.reservar("a");
        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void recusaNaoProlongaOBloqueio() {
        esgotar("a");
        for (int minuto = 0; minuto < 14; minuto++) {
            relogio.avancar(Duration.ofMinutes(1));
            assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);
        }

        relogio.avancar(Duration.ofMinutes(1));
        assertThatCode(() -> esgotar("a")).doesNotThrowAnyException();
    }

    @Test
    void devolveSomenteAReservaInformada() {
        contador.reservar("a");
        contador.reservar("a");
        ContadorDeTentativas<String>.Reserva reserva = contador.reservar("a");

        reserva.devolver();
        reserva.devolver();

        contador.reservar("a");
        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void limpaAChave() {
        esgotar("a");

        contador.limpar("a");

        assertThatCode(() -> esgotar("a")).doesNotThrowAnyException();
    }

    @Test
    void descartaEntradasExpiradas() {
        contador.reservar("a");
        contador.reservar("b");
        relogio.avancar(JANELA);

        contador.reservar("c");

        assertThat(contador.quantidadeDeEntradas()).isEqualTo(1);
    }

    @Test
    void descartaAEntradaMenosUsadaAoAtingirOMaximo() {
        esgotar("a");
        contador.reservar("b");
        contador.reservar("c");
        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);

        contador.reservar("d");

        assertThat(contador.quantidadeDeEntradas()).isEqualTo(3);
        assertThatThrownBy(() -> contador.reservar("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void rajadaSimultaneaNaoPassaDoLimite() throws Exception {
        AtomicInteger aceitas = new AtomicInteger();
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<?>> chamadas = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(50)) {
            for (int i = 0; i < 200; i++) {
                chamadas.add(executor.submit(() -> {
                    largada.await();
                    try {
                        contador.reservar("a");
                        aceitas.incrementAndGet();
                    } catch (MuitasTentativasException esperada) {
                        return null;
                    }
                    return null;
                }));
            }
            largada.countDown();
            for (var chamada : chamadas) {
                chamada.get();
            }
        }

        assertThat(aceitas).hasValue(3);
    }

    private void esgotar(String chave) {
        for (int i = 0; i < 3; i++) {
            contador.reservar(chave);
        }
    }
}
