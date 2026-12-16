package br.com.ananias.loja.service;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.TokenResponse;
import br.com.ananias.loja.exception.MuitasTentativasException;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.model.ClienteAutenticado;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class AutenticacaoService {

    private final ClienteService clientes;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final VagasDeSenha vagas;
    private final ContadorDeTentativas<Origem> falhasPorEmail;
    private final ContadorDeTentativas<String> falhasPorIp;
    private final ContadorDeTentativas<String> cadastrosPorIp;

    AutenticacaoService(ClienteService clientes, AuthenticationManager authenticationManager, TokenService tokens,
                        VagasDeSenha vagas, LimitesProperties limites, Clock relogio) {
        this.clientes = clientes;
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.vagas = vagas;
        this.falhasPorEmail = new ContadorDeTentativas<>(
                limites.loginPorEmail(), limites.loginJanela(), limites.maximoDeEntradas(), relogio);
        this.falhasPorIp = new ContadorDeTentativas<>(
                limites.loginPorIp(), limites.loginJanela(), limites.maximoDeEntradas(), relogio);
        this.cadastrosPorIp = new ContadorDeTentativas<>(
                limites.cadastroPorIp(), limites.cadastroJanela(), limites.maximoDeEntradas(), relogio);
    }

    public ClienteResponse cadastrar(String nome, String email, String senha, String ip) {
        ContadorDeTentativas<String>.Reserva reserva = cadastrosPorIp.reservar(ip);
        try {
            return vagas.executar(() -> clientes.cadastrar(nome, email, senha));
        } catch (SemVagaException erro) {
            reserva.devolver();
            throw erro;
        }
    }

    public TokenResponse entrar(String email, String senha, String ip) {
        Origem origem = new Origem(ClienteService.normalizar(email), ip);
        ContadorDeTentativas<String>.Reserva doIp = falhasPorIp.reservar(ip);
        ContadorDeTentativas<Origem>.Reserva doEmail;
        try {
            doEmail = falhasPorEmail.reservar(origem);
        } catch (MuitasTentativasException erro) {
            doIp.devolver();
            throw erro;
        }

        ClienteAutenticado cliente;
        try {
            Authentication autenticacao = vagas.executar(() -> authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, senha)));
            cliente = (ClienteAutenticado) autenticacao.getPrincipal();
            if (!clientes.estaAtivo(cliente.id())) {
                throw new BadCredentialsException("Cliente bloqueado");
            }
        } catch (BadCredentialsException erro) {
            throw erro;
        } catch (RuntimeException erro) {
            doEmail.devolver();
            doIp.devolver();
            throw erro;
        }
        falhasPorEmail.limpar(origem);
        doIp.devolver();
        return TokenResponse.de(tokens.gerar(cliente.id()));
    }

    private record Origem(String email, String ip) {
    }
}
