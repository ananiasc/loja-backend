package br.com.ananias.loja.service;

import br.com.ananias.loja.RelogioDeTeste;
import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.exception.MuitasTentativasException;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.model.ClienteAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AutenticacaoServiceTest {

    private static final String IP = "203.0.113.1";
    private static final String OUTRO_IP = "203.0.113.2";
    private static final String CERTA = "senha-certa";
    private static final String ERRADA = "senha-errada";
    private static final String BLOQUEADA = "bloqueada@loja.com";

    private final RelogioDeTeste relogio = new RelogioDeTeste();
    private final LimitesProperties limites = new LimitesProperties(
            5, 30, Duration.ofMinutes(15), 10, Duration.ofHours(1), 100, 4, Duration.ofSeconds(5));

    @Mock
    private ClienteService clientes;

    @Mock
    private AuthenticationManager gerente;

    @Mock
    private TokenService tokens;

    private AutenticacaoService service;

    @BeforeEach
    void preparar() {
        service = criar(new VagasDeSenha(limites));
        when(gerente.authenticate(any())).thenAnswer(chamada -> {
            Authentication pedido = chamada.getArgument(0);
            if (!CERTA.equals(pedido.getCredentials())) {
                throw new BadCredentialsException("inválida");
            }
            if (BLOQUEADA.equals(pedido.getName())) {
                return UsernamePasswordAuthenticationToken.authenticated(
                        new ClienteAutenticado(2L, BLOQUEADA, "hash"), null, List.of());
            }
            ClienteAutenticado cliente = new ClienteAutenticado(1L, "maria@loja.com", "hash");
            return UsernamePasswordAuthenticationToken.authenticated(cliente, null, List.of());
        });
        when(clientes.estaAtivo(1L)).thenReturn(true);
        when(clientes.estaAtivo(2L)).thenReturn(false);
        when(tokens.gerar(1L)).thenReturn(Jwt.withTokenValue("token").header("alg", "HS256")
                .expiresAt(Instant.parse("2026-12-14T13:00:00Z")).subject("1").build());
    }

    @Test
    void bloqueiaOParEmailEIpDepoisDeCincoFalhas() {
        falhar("maria@loja.com", IP, 5);

        assertThatThrownBy(() -> service.entrar(" MARIA@loja.com ", CERTA, IP))
                .isInstanceOf(MuitasTentativasException.class);

        verify(gerente, times(5)).authenticate(any());
        assertThat(service.entrar("maria@loja.com", CERTA, OUTRO_IP).token()).isEqualTo("token");
    }

    @Test
    void liberaQuandoAJanelaExpira() {
        falhar("maria@loja.com", IP, 5);
        relogio.avancar(Duration.ofMinutes(15));

        assertThat(service.entrar("maria@loja.com", CERTA, IP).token()).isEqualTo("token");
    }

    @Test
    void loginCertoZeraOPar() {
        falhar("maria@loja.com", IP, 4);
        service.entrar("maria@loja.com", CERTA, IP);

        falhar("maria@loja.com", IP, 5);
        assertBloqueado("maria@loja.com", IP);
    }

    @Test
    void loginCertoNaoZeraNemSomaNoIp() {
        for (int i = 0; i < 29; i++) {
            falhar("cliente" + i + "@loja.com", IP, 1);
        }
        for (int i = 0; i < 10; i++) {
            service.entrar("maria@loja.com", CERTA, IP);
        }

        falhar("ultima@loja.com", IP, 1);
        assertBloqueado("outra@loja.com", IP);
    }

    @Test
    void recusaDoParNaoSomaNoIp() {
        falhar("maria@loja.com", IP, 5);
        for (int i = 0; i < 50; i++) {
            assertBloqueado("maria@loja.com", IP);
        }

        falhar("outra@loja.com", IP, 5);
    }

    @Test
    void rajadaSimultaneaConfereSomenteCincoSenhas() throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<?>> chamadas = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(50)) {
            for (int i = 0; i < 50; i++) {
                chamadas.add(executor.submit(() -> {
                    largada.await();
                    assertThatThrownBy(() -> service.entrar("maria@loja.com", ERRADA, IP))
                            .isInstanceOfAny(BadCredentialsException.class, MuitasTentativasException.class);
                    return null;
                }));
            }
            largada.countDown();
            for (Future<?> chamada : chamadas) {
                chamada.get();
            }
        }

        verify(gerente, times(5)).authenticate(any());
    }

    @Test
    void faltaDeVagaEErroInternoNaoContamComoFalha() {
        VagasDeSenha vagas = mock(VagasDeSenha.class);
        when(vagas.executar(any()))
                .thenThrow(new SemVagaException(), new SemVagaException(), new SemVagaException())
                .thenThrow(new InternalAuthenticationServiceException("banco"))
                .thenThrow(new InternalAuthenticationServiceException("banco"))
                .thenThrow(new BadCredentialsException("inválida"));
        service = criar(vagas);
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> service.entrar("maria@loja.com", CERTA, IP))
                    .isInstanceOf(SemVagaException.class);
        }
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> service.entrar("maria@loja.com", CERTA, IP))
                    .isInstanceOf(InternalAuthenticationServiceException.class);
        }

        falhar("maria@loja.com", IP, 5);
        assertBloqueado("maria@loja.com", IP);
    }

    @Test
    void clienteBloqueadoComSenhaCertaRecebeOMesmoErroDaSenhaErrada() {
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP))
                .isExactlyInstanceOf(BadCredentialsException.class);

        verify(tokens, never()).gerar(any());
    }

    @Test
    void ativoEBloqueadoFazemAMesmaConsultaDepoisDaSenha() {
        service.entrar("maria@loja.com", CERTA, IP);
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP)).isInstanceOf(BadCredentialsException.class);

        verify(clientes).estaAtivo(1L);
        verify(clientes).estaAtivo(2L);
    }

    @Test
    void senhaErradaNaoConsultaASituacao() {
        falhar(BLOQUEADA, IP, 1);

        verify(clientes, never()).estaAtivo(any());
    }

    @Test
    void erroAoConsultarASituacaoNaoContaComoFalha() {
        when(clientes.estaAtivo(1L)).thenThrow(new IllegalStateException("banco"));
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.entrar("maria@loja.com", CERTA, IP))
                    .isInstanceOf(IllegalStateException.class);
        }

        falhar("maria@loja.com", IP, 5);
        assertBloqueado("maria@loja.com", IP);
    }

    @Test
    void loginDeClienteBloqueadoContaComoFalha() {
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP))
                    .isInstanceOf(BadCredentialsException.class);
        }

        assertBloqueado(BLOQUEADA, IP);
    }

    @Test
    void limitaCadastrosPorIpEmUmaHora() {
        when(clientes.cadastrar(anyString(), anyString(), anyString()))
                .thenReturn(new ClienteResponse(1L, "Maria", "maria@loja.com"));
        for (int i = 0; i < 10; i++) {
            service.cadastrar("Maria", "maria@loja.com", CERTA, IP);
        }

        assertThatThrownBy(() -> service.cadastrar("Maria", "maria@loja.com", CERTA, IP))
                .isInstanceOf(MuitasTentativasException.class);
        verify(clientes, times(10)).cadastrar(anyString(), anyString(), anyString());
        service.cadastrar("Maria", "maria@loja.com", CERTA, OUTRO_IP);

        relogio.avancar(Duration.ofHours(1));
        service.cadastrar("Maria", "maria@loja.com", CERTA, IP);
    }

    private AutenticacaoService criar(VagasDeSenha vagas) {
        return new AutenticacaoService(clientes, gerente, tokens, vagas, limites, relogio);
    }

    private void falhar(String email, String ip, int vezes) {
        for (int i = 0; i < vezes; i++) {
            assertThatThrownBy(() -> service.entrar(email, ERRADA, ip)).isInstanceOf(BadCredentialsException.class);
        }
    }

    private void assertBloqueado(String email, String ip) {
        assertThatThrownBy(() -> service.entrar(email, ERRADA, ip)).isInstanceOf(MuitasTentativasException.class);
    }
}
