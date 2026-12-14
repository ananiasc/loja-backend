package br.com.ananias.loja.controller;

import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.service.ClienteService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping("/eu")
    ClienteResponse eu(@AuthenticationPrincipal Jwt jwt) {
        return service.buscar(Long.valueOf(jwt.getSubject()));
    }
}
