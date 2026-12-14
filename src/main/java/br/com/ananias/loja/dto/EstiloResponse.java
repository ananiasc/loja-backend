package br.com.ananias.loja.dto;

import br.com.ananias.loja.model.Estilo;

public record EstiloResponse(String nome, String slug, String imagemUrl) {

    public static EstiloResponse de(Estilo estilo) {
        return new EstiloResponse(estilo.getNome(), estilo.getSlug(), estilo.getImagemUrl());
    }
}
