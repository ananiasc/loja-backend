package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.ProdutoDeTeste;
import br.com.ananias.loja.dto.EstiloResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.dto.SecaoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Estilo;
import br.com.ananias.loja.model.Secao;
import br.com.ananias.loja.model.TipoSecao;
import br.com.ananias.loja.repository.EstiloRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import br.com.ananias.loja.repository.SecaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class HomepageServiceImplTest {

    @Mock
    private SecaoRepository secoes;

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private EstiloRepository estilos;

    @InjectMocks
    private HomepageServiceImpl service;

    @Test
    void listaSecoesAtivasNaOrdemDoRepositorio() {
        Secao novidades = secao("new-arrivals", TipoSecao.PRODUTOS);
        Secao estilo = secao("dress-style", TipoSecao.ESTILOS);
        given(secoes.findByAtivaTrueOrderByOrdemAscIdAsc()).willReturn(List.of(novidades, estilo));

        assertThat(service.listarSecoes())
                .extracting(SecaoResponse::slug, SecaoResponse::tipo)
                .containsExactly(
                        tuple("new-arrivals", TipoSecao.PRODUTOS),
                        tuple("dress-style", TipoSecao.ESTILOS));
    }

    @Test
    void listaProdutosDaSecaoDeProdutosComOLimitePedido() {
        Secao novidades = mock(Secao.class);
        given(novidades.getId()).willReturn(3L);
        given(secoes.findBySlugAndTipoAndAtivaTrue("new-arrivals", TipoSecao.PRODUTOS))
                .willReturn(Optional.of(novidades));
        given(produtos.listarDaSecao(3L, Limit.of(2))).willReturn(List.of(
                new ProdutoDeTeste("Camisa xadrez", "180.00").produto(),
                new ProdutoDeTeste("Calça jeans skinny", "240.00").precoOriginal("260.00").produto()));

        assertThat(service.listarProdutos("new-arrivals", 2))
                .extracting(ProdutoResponse::nome, ProdutoResponse::percentualDesconto)
                .containsExactly(
                        tuple("Camisa xadrez", null),
                        tuple("Calça jeans skinny", 8));
    }

    @Test
    void naoEncontraSecaoInexistenteInativaOuDeOutroTipo() {
        given(secoes.findBySlugAndTipoAndAtivaTrue("dress-style", TipoSecao.PRODUTOS)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.listarProdutos("dress-style", 4))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Seção não encontrada");
        verifyNoInteractions(produtos);
    }

    @Test
    void listaEstilosComONomeDaImagem() {
        Estilo casual = mock(Estilo.class);
        given(casual.getNome()).willReturn("Casual");
        given(casual.getSlug()).willReturn("casual");
        given(casual.getImagemUrl()).willReturn("http://localhost:1/bucket-de-teste/casual.avif");
        Estilo semImagem = mock(Estilo.class);
        given(semImagem.getNome()).willReturn("Academia");
        given(estilos.findByAtivoTrueOrderByOrdemAscIdAsc()).willReturn(List.of(casual, semImagem));

        assertThat(service.listarEstilos())
                .extracting(EstiloResponse::nome, EstiloResponse::imagem)
                .containsExactly(
                        tuple("Casual", "casual.avif"),
                        tuple("Academia", null));
    }

    @Test
    void listaSoEstilosAtivos() {
        given(estilos.findByAtivoTrueOrderByOrdemAscIdAsc()).willReturn(List.of());

        assertThat(service.listarEstilos()).isEmpty();

        verify(estilos).findByAtivoTrueOrderByOrdemAscIdAsc();
        verifyNoMoreInteractions(estilos);
    }

    private static Secao secao(String slug, TipoSecao tipo) {
        Secao secao = mock(Secao.class);
        given(secao.getSlug()).willReturn(slug);
        given(secao.getTipo()).willReturn(tipo);
        return secao;
    }
}
