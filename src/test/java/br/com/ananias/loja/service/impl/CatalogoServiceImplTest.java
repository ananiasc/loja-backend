package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.ProdutoDeTeste;
import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Categoria;
import br.com.ananias.loja.model.OrdemProduto;
import br.com.ananias.loja.repository.CategoriaRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceImplTest {

    @Mock
    private ProdutoRepository produtos;

    @Mock
    private CategoriaRepository categorias;

    @InjectMocks
    private CatalogoServiceImpl service;

    @Test
    void listaSoCategoriasAtivasPeloNome() {
        given(categorias.findByAtivoTrue(Sort.by("nome"))).willReturn(List.of(
                new Categoria("Monitores", "monitores"), new Categoria("Periféricos", "perifericos")));

        assertThat(service.listarCategorias())
                .extracting(CategoriaResponse::slug)
                .containsExactly("monitores", "perifericos");
        verify(categorias, never()).findAll(any(Sort.class));
    }

    @Test
    void pesquisaSemEspacosNasPontasComAOrdemEAPaginaPedidas() {
        PageRequest pedido = PageRequest.of(1, 2, OrdemProduto.MAIOR_PRECO.sort());
        given(produtos.pesquisar("tecl", "perifericos", pedido)).willReturn(
                new PageImpl<>(List.of(new ProdutoDeTeste("Teclado", "349.90").produto()), pedido, 3));

        Page<ProdutoResponse> pagina = service.pesquisar(" tecl ", " perifericos ", OrdemProduto.MAIOR_PRECO, 1, 2);

        assertThat(pagina.getContent()).extracting(ProdutoResponse::nome).containsExactly("Teclado");
        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pagina.getTotalPages()).isEqualTo(2);
    }

    @Test
    void desempataAOrdemPeloId() {
        assertThat(OrdemProduto.NOME.sort()).isEqualTo(Sort.by("nome").and(Sort.by("id")));
        assertThat(OrdemProduto.MENOR_PRECO.sort()).isEqualTo(Sort.by("preco").and(Sort.by("id")));
        assertThat(OrdemProduto.MAIOR_PRECO.sort()).isEqualTo(Sort.by("preco").descending().and(Sort.by("id")));
    }

    @Test
    void buscaProdutoAtivo() {
        given(produtos.findByIdAndAtivoTrueAndCategoriaAtivoTrue(7L))
                .willReturn(Optional.of(new ProdutoDeTeste("Teclado", "349.90").id(7).produto()));

        assertThat(service.buscar(7L).nome()).isEqualTo("Teclado");
    }

    @Test
    void naoEncontraProdutoDeCategoriaInativa() {
        given(produtos.findByIdAndAtivoTrueAndCategoriaAtivoTrue(8L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(8L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Produto não encontrado");
        verify(produtos, never()).findById(any());
    }

    @Test
    void naoEncontraProdutoInativoOuInexistente() {
        given(produtos.findByIdAndAtivoTrueAndCategoriaAtivoTrue(7L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(7L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Produto não encontrado");
    }
}
