package br.com.ananias.loja.model;

import org.springframework.data.domain.Sort;

public enum OrdemProduto {

    NOME(Sort.by("nome")),
    MENOR_PRECO(Sort.by("preco")),
    MAIOR_PRECO(Sort.by("preco").descending());

    private final Sort sort;

    OrdemProduto(Sort sort) {
        this.sort = sort.and(Sort.by("id"));
    }

    public Sort sort() {
        return sort;
    }
}
