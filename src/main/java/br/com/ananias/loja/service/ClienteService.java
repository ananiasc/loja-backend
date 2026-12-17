package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.ClienteResponse;

import java.util.Locale;

public interface ClienteService {

    ClienteResponse cadastrar(String nome, String email, String senha);

    ClienteResponse buscar(Long id);

    boolean estaAtivo(Long id);

    static String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
