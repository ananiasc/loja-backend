package br.com.ananias.loja.dto;

public class ReservaDeLogin {

    private final OrigemDoLogin origem;
    private ReservaDeTentativa doIp;
    private ReservaDeTentativa doEmail;

    public ReservaDeLogin(OrigemDoLogin origem) {
        this.origem = origem;
    }

    public OrigemDoLogin getOrigem() {
        return origem;
    }

    public ReservaDeTentativa getDoIp() {
        return doIp;
    }

    public void setDoIp(ReservaDeTentativa doIp) {
        this.doIp = doIp;
    }

    public ReservaDeTentativa getDoEmail() {
        return doEmail;
    }

    public void setDoEmail(ReservaDeTentativa doEmail) {
        this.doEmail = doEmail;
    }
}
