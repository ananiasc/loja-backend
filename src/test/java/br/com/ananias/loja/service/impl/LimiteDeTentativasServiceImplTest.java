package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.RelogioDeTeste;
import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.dto.ReservaDeLogin;
import br.com.ananias.loja.dto.ReservaDeTentativa;
import br.com.ananias.loja.exception.MuitasTentativasException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;

class LimiteDeTentativasServiceImplTest {

    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final String IP = "203.0.113.1";
    private static final String OUTRO_IP = "203.0.113.2";

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final LimiteDeTentativasServiceImpl curto = new LimiteDeTentativasServiceImpl(
            new LimitesProperties(3, 30, JANELA, 3, JANELA, 3, 4, Duration.ofSeconds(5)), relogio);
    private final LimiteDeTentativasServiceImpl service = new LimiteDeTentativasServiceImpl(
            new LimitesProperties(5, 30, JANELA, 10, Duration.ofHours(1), 100, 4, Duration.ofSeconds(5)), relogio);

    @Test
    void recusaAcimaDoLimiteEInformaAEspera() {
        curto.reservarCadastro("a");
        relogio.avancar(Duration.ofMinutes(5));
        curto.reservarCadastro("a");
        curto.reservarCadastro("a");

        MuitasTentativasException erro =
                catchThrowableOfType(MuitasTentativasException.class, () -> curto.reservarCadastro("a"));

        assertThat(erro.getEspera()).isEqualTo(Duration.ofMinutes(10));
        assertThatCode(() -> curto.reservarCadastro("b")).doesNotThrowAnyException();
    }

    @Test
    void liberaUmaTentativaPorVezConformeAJanelaDesliza() {
        curto.reservarCadastro("a");
        relogio.avancar(Duration.ofMinutes(14));
        curto.reservarCadastro("a");
        curto.reservarCadastro("a");

        relogio.avancar(Duration.ofSeconds(59));
        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);

        relogio.avancar(Duration.ofSeconds(1));
        curto.reservarCadastro("a");
        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void recusaNaoProlongaOBloqueio() {
        esgotarCadastro("a");
        for (int minuto = 0; minuto < 14; minuto++) {
            relogio.avancar(Duration.ofMinutes(1));
            assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);
        }

        relogio.avancar(Duration.ofMinutes(1));
        assertThatCode(() -> esgotarCadastro("a")).doesNotThrowAnyException();
    }

    @Test
    void devolveSomenteAReservaInformada() {
        curto.reservarCadastro("a");
        curto.reservarCadastro("a");
        ReservaDeTentativa reserva = curto.reservarCadastro("a");

        curto.devolverCadastro(reserva);
        curto.devolverCadastro(reserva);

        curto.reservarCadastro("a");
        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void devolverReservaQueNaoSaiuDaJanelaNaoMudaNada() {
        esgotarCadastro("a");

        curto.devolverCadastro(mock(ReservaDeTentativa.class));

        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void limpaOParDoLogin() {
        curto.reservarLogin("maria@loja.com", IP);
        curto.reservarLogin("maria@loja.com", IP);
        ReservaDeLogin ultima = curto.reservarLogin("maria@loja.com", IP);
        assertThatThrownBy(() -> curto.reservarLogin("maria@loja.com", IP))
                .isInstanceOf(MuitasTentativasException.class);

        curto.limparLogin(ultima);

        assertThatCode(() -> esgotarLogin(curto, "maria@loja.com", 3)).doesNotThrowAnyException();
    }

    @Test
    void descartaEntradasExpiradas() {
        curto.reservarCadastro("a");
        curto.reservarCadastro("b");
        relogio.avancar(JANELA);

        curto.reservarCadastro("c");

        assertThat(curto.quantidadeDeEntradasDoCadastro()).isEqualTo(1);
    }

    @Test
    void descartaAEntradaMenosUsadaAoAtingirOMaximo() {
        esgotarCadastro("a");
        curto.reservarCadastro("b");
        curto.reservarCadastro("c");
        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);

        curto.reservarCadastro("d");

        assertThat(curto.quantidadeDeEntradasDoCadastro()).isEqualTo(3);
        assertThatThrownBy(() -> curto.reservarCadastro("a")).isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void rajadaSimultaneaNaoPassaDoLimite() throws Exception {
        assertThat(aceitasNaRajada(() -> curto.reservarCadastro("a"))).isEqualTo(3);
    }

    @Test
    void bloqueiaOParEmailEIpDepoisDeCincoFalhas() {
        esgotarLogin(service, "maria@loja.com", 5);

        assertThatThrownBy(() -> service.reservarLogin(" MARIA@loja.com ", IP))
                .isInstanceOf(MuitasTentativasException.class);
        assertThatCode(() -> service.reservarLogin("maria@loja.com", OUTRO_IP)).doesNotThrowAnyException();
    }

    @Test
    void liberaOLoginQuandoAJanelaExpira() {
        esgotarLogin(service, "maria@loja.com", 5);
        relogio.avancar(JANELA);

        assertThatCode(() -> service.reservarLogin("maria@loja.com", IP)).doesNotThrowAnyException();
    }

    @Test
    void limparLoginZeraOPar() {
        esgotarLogin(service, "maria@loja.com", 4);
        service.limparLogin(service.reservarLogin("maria@loja.com", IP));

        esgotarLogin(service, "maria@loja.com", 5);
        assertThatThrownBy(() -> service.reservarLogin("maria@loja.com", IP))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void limparLoginNaoZeraNemSomaNoIp() {
        for (int i = 0; i < 29; i++) {
            service.reservarLogin("cliente" + i + "@loja.com", IP);
        }
        for (int i = 0; i < 10; i++) {
            service.limparLogin(service.reservarLogin("maria@loja.com", IP));
        }

        service.reservarLogin("ultima@loja.com", IP);
        assertThatThrownBy(() -> service.reservarLogin("outra@loja.com", IP))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void recusaDoParNaoSomaNoIp() {
        for (int i = 0; i < 20; i++) {
            service.reservarLogin("cliente" + i + "@loja.com", IP);
        }
        esgotarLogin(service, "maria@loja.com", 5);
        for (int i = 0; i < 50; i++) {
            assertThatThrownBy(() -> service.reservarLogin("maria@loja.com", IP))
                    .isInstanceOf(MuitasTentativasException.class);
        }

        assertThatCode(() -> esgotarLogin(service, "outra@loja.com", 5)).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.reservarLogin("mais@loja.com", IP))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void devolverLoginDevolveOParEOIp() {
        for (int i = 0; i < 40; i++) {
            service.devolverLogin(service.reservarLogin("maria@loja.com", IP));
        }

        esgotarLogin(service, "maria@loja.com", 5);
        assertThatThrownBy(() -> service.reservarLogin("maria@loja.com", IP))
                .isInstanceOf(MuitasTentativasException.class);
    }

    @Test
    void rajadaSimultaneaDeLoginReservaSomenteCinco() throws Exception {
        assertThat(aceitasNaRajada(() -> service.reservarLogin("maria@loja.com", IP))).isEqualTo(5);
    }

    @Test
    void limitaCadastrosPorIpEmUmaHora() {
        for (int i = 0; i < 10; i++) {
            service.reservarCadastro(IP);
        }

        assertThatThrownBy(() -> service.reservarCadastro(IP)).isInstanceOf(MuitasTentativasException.class);
        assertThatCode(() -> service.reservarCadastro(OUTRO_IP)).doesNotThrowAnyException();

        relogio.avancar(Duration.ofHours(1));
        assertThatCode(() -> service.reservarCadastro(IP)).doesNotThrowAnyException();
    }

    private void esgotarCadastro(String ip) {
        for (int i = 0; i < 3; i++) {
            curto.reservarCadastro(ip);
        }
    }

    private static void esgotarLogin(LimiteDeTentativasServiceImpl limite, String email, int vezes) {
        for (int i = 0; i < vezes; i++) {
            limite.reservarLogin(email, IP);
        }
    }

    private static int aceitasNaRajada(Callable<?> reserva) throws Exception {
        AtomicInteger aceitas = new AtomicInteger();
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<?>> chamadas = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(50)) {
            for (int i = 0; i < 200; i++) {
                chamadas.add(executor.submit(() -> {
                    largada.await();
                    try {
                        reserva.call();
                        aceitas.incrementAndGet();
                    } catch (MuitasTentativasException esperada) {
                        return null;
                    }
                    return null;
                }));
            }
            largada.countDown();
            for (Future<?> chamada : chamadas) {
                chamada.get();
            }
        }
        return aceitas.get();
    }
}
