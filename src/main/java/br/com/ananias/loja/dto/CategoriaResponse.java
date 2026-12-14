package br.com.ananias.loja.dto;

import br.com.ananias.loja.model.Categoria;

public record CategoriaResponse(Long id, String nome, String slug) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNome(), categoria.getSlug());
    }
}
