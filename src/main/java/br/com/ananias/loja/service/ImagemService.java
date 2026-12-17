package br.com.ananias.loja.service;

import br.com.ananias.loja.model.Imagem;

public interface ImagemService {

    int TAMANHO_MAXIMO = 5 * 1024 * 1024;

    Imagem buscar(String nome);
}
