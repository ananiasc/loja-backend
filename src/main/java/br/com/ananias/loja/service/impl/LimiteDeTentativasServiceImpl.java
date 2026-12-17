package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.config.LimitesProperties;
import br.com.ananias.loja.dto.OrigemDoLogin;
import br.com.ananias.loja.dto.RegraDeTentativas;
import br.com.ananias.loja.dto.ReservaDeLogin;
import br.com.ananias.loja.dto.ReservaDeTentativa;
import br.com.ananias.loja.exception.MuitasTentativasException;
import br.com.ananias.loja.service.ClienteService;
import br.com.ananias.loja.service.LimiteDeTentativasService;
import br.com.ananias.loja.service.impl.tentativa.JanelaDeTentativas;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class LimiteDeTentativasServiceImpl implements LimiteDeTentativasService {

    private final JanelaDeTentativas<OrigemDoLogin> falhasPorEmail;
    private final JanelaDeTentativas<String> falhasPorIp;
    private final JanelaDeTentativas<String> cadastrosPorIp;

    public LimiteDeTentativasServiceImpl(LimitesProperties limites, Clock relogio) {
        this.falhasPorEmail = new JanelaDeTentativas<>(regraDoLogin(limites, limites.loginPorEmail()), relogio);
        this.falhasPorIp = new JanelaDeTentativas<>(regraDoLogin(limites, limites.loginPorIp()), relogio);
        this.cadastrosPorIp = new JanelaDeTentativas<>(regraDoCadastro(limites), relogio);
    }

    @Override
    public ReservaDeLogin reservarLogin(String email, String ip) {
        ReservaDeLogin reserva = new ReservaDeLogin(new OrigemDoLogin(ClienteService.normalizar(email), ip));
        reserva.setDoIp(falhasPorIp.reservar(ip));
        try {
            reserva.setDoEmail(falhasPorEmail.reservar(reserva.getOrigem()));
        } catch (MuitasTentativasException erro) {
            falhasPorIp.devolver(reserva.getDoIp());
            throw erro;
        }
        return reserva;
    }

    @Override
    public void devolverLogin(ReservaDeLogin reserva) {
        falhasPorEmail.devolver(reserva.getDoEmail());
        falhasPorIp.devolver(reserva.getDoIp());
    }

    @Override
    public void limparLogin(ReservaDeLogin reserva) {
        falhasPorEmail.limpar(reserva.getOrigem());
        falhasPorIp.devolver(reserva.getDoIp());
    }

    @Override
    public ReservaDeTentativa reservarCadastro(String ip) {
        return cadastrosPorIp.reservar(ip);
    }

    @Override
    public void devolverCadastro(ReservaDeTentativa reserva) {
        cadastrosPorIp.devolver(reserva);
    }

    int quantidadeDeEntradasDoCadastro() {
        return cadastrosPorIp.quantidadeDeEntradas();
    }

    private static RegraDeTentativas regraDoLogin(LimitesProperties limites, int limite) {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(limite);
        regra.setJanela(limites.loginJanela());
        regra.setMaximoDeEntradas(limites.maximoDeEntradas());
        return regra;
    }

    private static RegraDeTentativas regraDoCadastro(LimitesProperties limites) {
        RegraDeTentativas regra = new RegraDeTentativas();
        regra.setLimite(limites.cadastroPorIp());
        regra.setJanela(limites.cadastroJanela());
        regra.setMaximoDeEntradas(limites.maximoDeEntradas());
        return regra;
    }
}
