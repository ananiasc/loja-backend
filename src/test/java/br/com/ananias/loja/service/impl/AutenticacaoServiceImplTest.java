package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.OrigemDoLogin;
import br.com.ananias.loja.dto.ReservaDeLogin;
import br.com.ananias.loja.dto.ReservaDeTentativa;
import br.com.ananias.loja.exception.MuitasTentativasException;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.model.ClienteAutenticado;
import br.com.ananias.loja.service.ClienteService;
import br.com.ananias.loja.service.LimiteDeTentativasService;
import br.com.ananias.loja.service.TokenService;
import br.com.ananias.loja.service.VagasDeSenhaService;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AutenticacaoServiceImplTest {

    private static final String IP = "203.0.113.1";
    private static final String CERTA = "senha-certa";
    private static final String ERRADA = "senha-errada";
    private static final String MARIA = "maria@loja.com";
    private static final String BLOQUEADA = "bloqueada@loja.com";

    private final LimitesProperties limites = new LimitesProperties(
            5, 30, Duration.ofMinutes(15), 10, Duration.ofHours(1), 100, 4, Duration.ofSeconds(5));
    private final ReservaDeLogin reservaDeLogin = new ReservaDeLogin(new OrigemDoLogin(MARIA, IP));
    private final ReservaDeTentativa reservaDeCadastro = mock(ReservaDeTentativa.class);

    @Mock
    private ClienteService clientes;

    @Mock
    private AuthenticationManager gerente;

    @Mock
    private TokenService tokens;

    @Mock
    private LimiteDeTentativasService tentativas;

    private AutenticacaoServiceImpl service;

    @BeforeEach
    void preparar() {
        service = criar(new VagasDeSenhaServiceImpl(limites));
        when(tentativas.reservarLogin(anyString(), anyString())).thenReturn(reservaDeLogin);
        when(tentativas.reservarCadastro(anyString())).thenReturn(reservaDeCadastro);
        when(gerente.authenticate(any())).thenAnswer(chamada -> {
            Authentication pedido = chamada.getArgument(0);
            if (!CERTA.equals(pedido.getCredentials())) {
                throw new BadCredentialsException("inválida");
            }
            if (BLOQUEADA.equals(pedido.getName())) {
                return UsernamePasswordAuthenticationToken.authenticated(
                        new ClienteAutenticado(2L, BLOQUEADA, "hash"), null, List.of());
            }
            ClienteAutenticado cliente = new ClienteAutenticado(1L, MARIA, "hash");
            return UsernamePasswordAuthenticationToken.authenticated(cliente, null, List.of());
        });
        when(clientes.estaAtivo(1L)).thenReturn(true);
        when(clientes.estaAtivo(2L)).thenReturn(false);
        when(tokens.gerar(1L)).thenReturn(Jwt.withTokenValue("token").header("alg", "HS256")
                .expiresAt(Instant.parse("2026-12-14T13:00:00Z")).subject("1").build());
    }

    @Test
    void loginAcimaDoLimiteNaoConfereASenha() {
        when(tentativas.reservarLogin(MARIA, IP)).thenThrow(new MuitasTentativasException(Duration.ofMinutes(3)));

        assertThatThrownBy(() -> service.entrar(MARIA, CERTA, IP)).isInstanceOf(MuitasTentativasException.class);

        verify(gerente, never()).authenticate(any());
    }

    @Test
    void reservaOLoginComOEmailEOIpRecebidos() {
        service.entrar(" MARIA@loja.com ", CERTA, IP);

        verify(tentativas).reservarLogin(" MARIA@loja.com ", IP);
    }

    @Test
    void loginCertoLimpaAReserva() {
        assertThat(service.entrar(MARIA, CERTA, IP).token()).isEqualTo("token");

        verify(tentativas).limparLogin(reservaDeLogin);
        verify(tentativas, never()).devolverLogin(any());
    }

    @Test
    void senhaErradaContaComoFalha() {
        assertThatThrownBy(() -> service.entrar(MARIA, ERRADA, IP)).isInstanceOf(BadCredentialsException.class);

        verify(tentativas, never()).devolverLogin(any());
        verify(tentativas, never()).limparLogin(any());
    }

    @Test
    void faltaDeVagaNaoContaComoFalha() {
        VagasDeSenhaService vagas = mock(VagasDeSenhaService.class);
        when(vagas.executar(any())).thenThrow(new SemVagaException());
        service = criar(vagas);

        assertThatThrownBy(() -> service.entrar(MARIA, CERTA, IP)).isInstanceOf(SemVagaException.class);

        verify(tentativas).devolverLogin(reservaDeLogin);
        verify(tentativas, never()).limparLogin(any());
    }

    @Test
    void erroInternoNaoContaComoFalha() {
        doThrow(new InternalAuthenticationServiceException("banco")).when(gerente).authenticate(any());

        assertThatThrownBy(() -> service.entrar(MARIA, CERTA, IP))
                .isInstanceOf(InternalAuthenticationServiceException.class);

        verify(tentativas).devolverLogin(reservaDeLogin);
    }

    @Test
    void erroAoConsultarASituacaoNaoContaComoFalha() {
        when(clientes.estaAtivo(1L)).thenThrow(new IllegalStateException("banco"));

        assertThatThrownBy(() -> service.entrar(MARIA, CERTA, IP)).isInstanceOf(IllegalStateException.class);

        verify(tentativas).devolverLogin(reservaDeLogin);
        verify(tokens, never()).gerar(any());
    }

    @Test
    void clienteBloqueadoComSenhaCertaRecebeOMesmoErroDaSenhaErrada() {
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP))
                .isExactlyInstanceOf(BadCredentialsException.class);

        verify(tokens, never()).gerar(any());
    }

    @Test
    void loginDeClienteBloqueadoContaComoFalha() {
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP)).isInstanceOf(BadCredentialsException.class);

        verify(tentativas, never()).devolverLogin(any());
        verify(tentativas, never()).limparLogin(any());
    }

    @Test
    void ativoEBloqueadoFazemAMesmaConsultaDepoisDaSenha() {
        service.entrar(MARIA, CERTA, IP);
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, CERTA, IP)).isInstanceOf(BadCredentialsException.class);

        verify(clientes).estaAtivo(1L);
        verify(clientes).estaAtivo(2L);
    }

    @Test
    void senhaErradaNaoConsultaASituacao() {
        assertThatThrownBy(() -> service.entrar(BLOQUEADA, ERRADA, IP)).isInstanceOf(BadCredentialsException.class);

        verify(clientes, never()).estaAtivo(any());
    }

    @Test
    void cadastroAcimaDoLimiteNaoCadastra() {
        when(tentativas.reservarCadastro(IP)).thenThrow(new MuitasTentativasException(Duration.ofMinutes(3)));

        assertThatThrownBy(() -> service.cadastrar("Maria", MARIA, CERTA, IP))
                .isInstanceOf(MuitasTentativasException.class);

        verify(clientes, never()).cadastrar(anyString(), anyString(), anyString());
    }

    @Test
    void cadastroFeitoMantemAReserva() {
        when(clientes.cadastrar(anyString(), anyString(), anyString()))
                .thenReturn(new ClienteResponse(1L, "Maria", MARIA));

        service.cadastrar("Maria", MARIA, CERTA, IP);

        verify(tentativas).reservarCadastro(IP);
        verify(tentativas, never()).devolverCadastro(any());
    }

    @Test
    void faltaDeVagaDevolveOCadastro() {
        VagasDeSenhaService vagas = mock(VagasDeSenhaService.class);
        when(vagas.executar(any())).thenThrow(new SemVagaException());
        service = criar(vagas);

        assertThatThrownBy(() -> service.cadastrar("Maria", MARIA, CERTA, IP)).isInstanceOf(SemVagaException.class);

        verify(tentativas).devolverCadastro(reservaDeCadastro);
    }

    private AutenticacaoServiceImpl criar(VagasDeSenhaService vagas) {
        return new AutenticacaoServiceImpl(clientes, gerente, tokens, vagas, tentativas);
    }
}
