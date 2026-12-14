package br.com.ananias.loja.controller;

import br.com.ananias.loja.dto.CadastroRequest;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.LoginRequest;
import br.com.ananias.loja.dto.TokenResponse;
import br.com.ananias.loja.model.ClienteAutenticado;
import br.com.ananias.loja.service.ClienteService;
import br.com.ananias.loja.service.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

    private final ClienteService clienteService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AutenticacaoController(ClienteService clienteService, AuthenticationManager authenticationManager,
                                  TokenService tokenService) {
        this.clienteService = clienteService;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    ClienteResponse cadastrar(@Valid @RequestBody CadastroRequest request) {
        return clienteService.cadastrar(request.nome(), request.email(), request.senha());
    }

    @PostMapping("/login")
    TokenResponse entrar(@Valid @RequestBody LoginRequest request) {
        Authentication autenticacao = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.senha()));
        ClienteAutenticado cliente = (ClienteAutenticado) autenticacao.getPrincipal();
        return TokenResponse.de(tokenService.gerar(cliente.id()));
    }
}
