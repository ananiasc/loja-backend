package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.ReservaDeLogin;
import br.com.ananias.loja.dto.ReservaDeTentativa;
import br.com.ananias.loja.dto.TokenResponse;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.model.ClienteAutenticado;
import br.com.ananias.loja.service.AutenticacaoService;
import br.com.ananias.loja.service.ClienteService;
import br.com.ananias.loja.service.LimiteDeTentativasService;
import br.com.ananias.loja.service.TokenService;
import br.com.ananias.loja.service.VagasDeSenhaService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AutenticacaoServiceImpl implements AutenticacaoService {

    private final ClienteService clientes;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokens;
    private final VagasDeSenhaService vagas;
    private final LimiteDeTentativasService tentativas;

    AutenticacaoServiceImpl(ClienteService clientes, AuthenticationManager authenticationManager, TokenService tokens,
                            VagasDeSenhaService vagas, LimiteDeTentativasService tentativas) {
        this.clientes = clientes;
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.vagas = vagas;
        this.tentativas = tentativas;
    }

    @Override
    public ClienteResponse cadastrar(String nome, String email, String senha, String ip) {
        ReservaDeTentativa reserva = tentativas.reservarCadastro(ip);
        try {
            return vagas.executar(() -> clientes.cadastrar(nome, email, senha));
        } catch (SemVagaException erro) {
            tentativas.devolverCadastro(reserva);
            throw erro;
        }
    }

    @Override
    public TokenResponse entrar(String email, String senha, String ip) {
        ReservaDeLogin reserva = tentativas.reservarLogin(email, ip);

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
            tentativas.devolverLogin(reserva);
            throw erro;
        }
        tentativas.limparLogin(reserva);
        return TokenResponse.de(tokens.gerar(cliente.id()));
    }
}
