package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.dto.AvaliacaoResponse;
import br.com.ananias.loja.dto.InstitucionalResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConteudoMockServiceImplTest {

    private final ConteudoMockServiceImpl service = new ConteudoMockServiceImpl();

    @Test
    void listaAvaliacoesVerificadasComNotaMaxima() {
        List<AvaliacaoResponse> avaliacoes = service.listarAvaliacoes();

        assertThat(avaliacoes).extracting(AvaliacaoResponse::autor)
                .containsExactly("Sarah M.", "Alex K.", "James L.", "Mooen");
        assertThat(avaliacoes).allMatch(avaliacao -> avaliacao.nota().compareTo(new BigDecimal("5.0")) == 0);
        assertThat(avaliacoes).allMatch(AvaliacaoResponse::verificado);
    }

    @Test
    void escreveAsAvaliacoesSemAspasCitandoALoja() {
        List<AvaliacaoResponse> avaliacoes = service.listarAvaliacoes();

        assertThat(avaliacoes.getFirst().texto()).startsWith("Fiquei impressionada com a qualidade");
        assertThat(avaliacoes).extracting(AvaliacaoResponse::texto)
                .allMatch(texto -> texto.contains("Shop.co"))
                .noneMatch(texto -> texto.contains("\""))
                .noneMatch(texto -> texto.contains("”"));
    }

    @Test
    void mostraEstatisticasEMarcas() {
        InstitucionalResponse institucional = service.buscarInstitucional();

        assertThat(institucional.estatisticas()).extracting(InstitucionalResponse.Estatistica::valor)
                .containsExactly("200+", "2.000+", "30.000+");
        assertThat(institucional.estatisticas()).extracting(InstitucionalResponse.Estatistica::rotulo)
                .containsExactly("Marcas internacionais", "Produtos de alta qualidade", "Clientes satisfeitos");
        assertThat(institucional.marcas()).extracting(InstitucionalResponse.Marca::nome)
                .containsExactly("Versace", "Zara", "Gucci", "Prada", "Calvin Klein");
        assertThat(institucional.marcas()).extracting(InstitucionalResponse.Marca::logo)
                .containsExactly("versace.svg", null, null, "prada.svg", "calvin-klein.svg");
    }
}
