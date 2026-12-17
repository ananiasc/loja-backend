package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.exception.SemVagaException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Timeout(10)
class VagasDeSenhaServiceImplTest {

    private final VagasDeSenhaServiceImpl vagas = new VagasDeSenhaServiceImpl(new LimitesProperties(
            5, 30, Duration.ofMinutes(15), 10, Duration.ofHours(1), 100, 4, Duration.ofMillis(50)));

    @Test
    void recusaAQuintaConferenciaSimultaneaELiberaDepois() throws Exception {
        CountDownLatch ocupadas = new CountDownLatch(4);
        CountDownLatch liberar = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 4; i++) {
                executor.submit(() -> vagas.executar(() -> {
                    ocupadas.countDown();
                    return esperar(liberar);
                }));
            }
            ocupadas.await();

            assertThatThrownBy(() -> vagas.executar(() -> "não executa")).isInstanceOf(SemVagaException.class);
            liberar.countDown();
        }

        assertThat(vagas.executar(() -> "ok")).isEqualTo("ok");
    }

    @Test
    void devolveAVagaQuandoAAcaoFalha() {
        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> vagas.executar(() -> {
                throw new IllegalStateException("falha");
            })).isInstanceOf(IllegalStateException.class);
        }

        assertThat(vagas.executar(() -> "ok")).isEqualTo("ok");
    }

    private static String esperar(CountDownLatch sinal) {
        try {
            sinal.await();
            return "ok";
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            return "interrompida";
        }
    }
}
