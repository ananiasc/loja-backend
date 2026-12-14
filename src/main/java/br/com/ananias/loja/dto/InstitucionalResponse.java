package br.com.ananias.loja.dto;

import java.util.List;

public record InstitucionalResponse(List<Estatistica> estatisticas, List<Marca> marcas) {

    public record Estatistica(String valor, String rotulo) {
    }

    public record Marca(String nome, String logoUrl) {
    }
}
