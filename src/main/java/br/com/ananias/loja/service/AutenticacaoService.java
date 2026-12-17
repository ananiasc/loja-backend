package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.ClienteResponse;
import br.com.ananias.loja.dto.TokenResponse;

public interface AutenticacaoService {

    ClienteResponse cadastrar(String nome, String email, String senha, String ip);

    TokenResponse entrar(String email, String senha, String ip);
}
