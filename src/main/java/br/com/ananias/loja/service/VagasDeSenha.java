package br.com.ananias.loja.service;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.exception.SemVagaException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
class VagasDeSenha {

    private final Semaphore vagas;
    private final Duration espera;

    VagasDeSenha(LimitesProperties limites) {
        this.vagas = new Semaphore(limites.senhasSimultaneas(), true);
        this.espera = limites.esperaPorVaga();
    }

    <T> T executar(Supplier<T> acao) {
        ocupar();
        try {
            return acao.get();
        } finally {
            vagas.release();
        }
    }

    private void ocupar() {
        try {
            if (!vagas.tryAcquire(espera.toMillis(), TimeUnit.MILLISECONDS)) {
                throw new SemVagaException();
            }
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new SemVagaException();
        }
    }
}
