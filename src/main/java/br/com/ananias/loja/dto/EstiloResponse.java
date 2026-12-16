package br.com.ananias.loja.dto;

import br.com.ananias.loja.model.Estilo;

public record EstiloResponse(String nome, String slug, String imagem) {

    public static EstiloResponse de(Estilo estilo) {
        return new EstiloResponse(estilo.getNome(), estilo.getSlug(), NomeDaImagem.de(estilo.getImagemUrl()));
    }
}
