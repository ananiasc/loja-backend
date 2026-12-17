package br.com.ananias.loja.service;

import java.util.function.Supplier;

public interface VagasDeSenhaService {

    <T> T executar(Supplier<T> acao);
}
