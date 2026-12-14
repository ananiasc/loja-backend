package br.com.ananias.loja.dto;

import br.com.ananias.loja.model.Produto;

import java.math.BigDecimal;

public record ProdutoResponse(
        Long id,
        String nome,
        String descricao,
        BigDecimal preco,
        BigDecimal precoOriginal,
        Integer percentualDesconto,
        BigDecimal nota,
        boolean disponivel,
        String imagem,
        CategoriaResponse categoria) {

    public static ProdutoResponse de(Produto produto) {
        return new ProdutoResponse(
                produto.getId(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getPreco(),
                produto.getPrecoOriginal(),
                produto.getPercentualDesconto(),
                produto.getNota(),
                produto.getEstoque() > 0,
                NomeDaImagem.de(produto.getImagemUrl()),
                CategoriaResponse.de(produto.getCategoria()));
    }
}
