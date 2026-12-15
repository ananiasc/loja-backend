package br.com.ananias.loja.dto;

import br.com.ananias.loja.ProdutoDeTeste;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ProdutoResponseTest {

    @ParameterizedTest
    @CsvSource({"240.00, 260.00, 8", "130.00, 160.00, 19", "212.00, 232.00, 9"})
    void calculaODescontoArredondado(String preco, String precoOriginal, int desconto) {
        ProdutoResponse produto = new ProdutoDeTeste("Produto", preco).precoOriginal(precoOriginal).resposta();

        assertThat(produto.percentualDesconto()).isEqualTo(desconto);
    }

    @Test
    void naoTemDescontoSemPrecoOriginal() {
        assertThat(new ProdutoDeTeste("Produto", "120.00").resposta().percentualDesconto()).isNull();
    }

    @Test
    void ficaIndisponivelSemEstoque() {
        assertThat(new ProdutoDeTeste("Produto", "120.00").resposta().disponivel()).isTrue();
        assertThat(new ProdutoDeTeste("Produto", "120.00").semEstoque().resposta().disponivel()).isFalse();
    }

    @Test
    void devolveSoONomeDaImagem() {
        ProdutoResponse produto = new ProdutoDeTeste("Produto", "120.00")
                .imagemUrl("http://localhost:1/bucket-de-teste/skinny-fit-jeans.avif")
                .resposta();

        assertThat(produto.imagem()).isEqualTo("skinny-fit-jeans.avif");
        assertThat(new ProdutoDeTeste("Produto", "120.00").resposta().imagem()).isNull();
    }
}
