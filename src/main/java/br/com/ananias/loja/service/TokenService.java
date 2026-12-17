package br.com.ananias.loja.service;

import org.springframework.security.oauth2.jwt.Jwt;

public interface TokenService {

    Jwt gerar(Long clienteId);
}
