package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.ReservaDeLogin;
import br.com.ananias.loja.dto.ReservaDeTentativa;

public interface LimiteDeTentativasService {

    ReservaDeLogin reservarLogin(String email, String ip);

    void devolverLogin(ReservaDeLogin reserva);

    void limparLogin(ReservaDeLogin reserva);

    ReservaDeTentativa reservarCadastro(String ip);

    void devolverCadastro(ReservaDeTentativa reserva);
}
