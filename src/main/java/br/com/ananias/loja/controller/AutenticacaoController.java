package br.com.ananias.loja.controller;

import br.com.ananias.loja.dto.CadastroRequest;
import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.LoginRequest;
import br.com.ananias.loja.dto.TokenResponse;
import br.com.ananias.loja.service.AutenticacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

    private final AutenticacaoService service;

    public AutenticacaoController(AutenticacaoService service) {
        this.service = service;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    ClienteResponse cadastrar(@Valid @RequestBody CadastroRequest request, HttpServletRequest conexao) {
        return service.cadastrar(request.nome(), request.email(), request.senha(), conexao.getRemoteAddr());
    }

    @PostMapping("/login")
    TokenResponse entrar(@Valid @RequestBody LoginRequest request, HttpServletRequest conexao) {
        return service.entrar(request.email(), request.senha(), conexao.getRemoteAddr());
    }
}
