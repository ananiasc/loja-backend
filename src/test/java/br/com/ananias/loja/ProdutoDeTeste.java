package br.com.ananias.loja;

import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.model.Categoria;
import br.com.ananias.loja.model.Produto;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

public class ProdutoDeTeste {

    private final Produto produto;

    public ProdutoDeTeste(String nome, String preco) {
        Categoria categoria = new Categoria("Periféricos", "perifericos");
        ReflectionTestUtils.setField(categoria, "id", 1L);
        produto = new Produto(nome, "Descrição de " + nome, new BigDecimal(preco), 5, categoria);
    }

    public ProdutoDeTeste id(long id) {
        ReflectionTestUtils.setField(produto, "id", id);
        return this;
    }

    public ProdutoDeTeste precoOriginal(String precoOriginal) {
        ReflectionTestUtils.setField(produto, "precoOriginal", new BigDecimal(precoOriginal));
        return this;
    }

    public ProdutoDeTeste nota(String nota) {
        ReflectionTestUtils.setField(produto, "nota", new BigDecimal(nota));
        return this;
    }

    public ProdutoDeTeste imagemUrl(String imagemUrl) {
        ReflectionTestUtils.setField(produto, "imagemUrl", imagemUrl);
        return this;
    }

    public ProdutoDeTeste semEstoque() {
        ReflectionTestUtils.setField(produto, "estoque", 0);
        return this;
    }

    public ProdutoDeTeste categoria(String nome, String slug) {
        Categoria categoria = new Categoria(nome, slug);
        ReflectionTestUtils.setField(categoria, "id", 2L);
        ReflectionTestUtils.setField(produto, "categoria", categoria);
        return this;
    }

    public Produto produto() {
        return produto;
    }

    public ProdutoResponse resposta() {
        return ProdutoResponse.de(produto);
    }
}
