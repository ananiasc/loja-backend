package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.exception.SemVagaException;
import br.com.ananias.loja.service.VagasDeSenhaService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class VagasDeSenhaServiceImpl implements VagasDeSenhaService {

    private final Semaphore vagas;
    private final Duration espera;

    public VagasDeSenhaServiceImpl(LimitesProperties limites) {
        this.vagas = new Semaphore(limites.senhasSimultaneas(), true);
        this.espera = limites.esperaPorVaga();
    }

    @Override
    public <T> T executar(Supplier<T> acao) {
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
