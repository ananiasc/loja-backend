package br.com.ananias.loja.dto;

import java.time.Duration;

public class RegraDeTentativas {

    private int limite;
    private Duration janela;
    private int maximoDeEntradas;

    public int getLimite() {
        return limite;
    }

    public void setLimite(int limite) {
        this.limite = limite;
    }

    public Duration getJanela() {
        return janela;
    }

    public void setJanela(Duration janela) {
        this.janela = janela;
    }

    public int getMaximoDeEntradas() {
        return maximoDeEntradas;
    }

    public void setMaximoDeEntradas(int maximoDeEntradas) {
        this.maximoDeEntradas = maximoDeEntradas;
    }
}
