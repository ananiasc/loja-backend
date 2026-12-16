package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.OrdemProduto;
import br.com.ananias.loja.repository.CategoriaRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogoService {

    private final ProdutoRepository produtos;
    private final CategoriaRepository categorias;

    public CatalogoService(ProdutoRepository produtos, CategoriaRepository categorias) {
        this.produtos = produtos;
        this.categorias = categorias;
    }

    public List<CategoriaResponse> listarCategorias() {
        return categorias.findByAtivoTrue(Sort.by("nome")).stream()
                .map(CategoriaResponse::de)
                .toList();
    }

    public Page<ProdutoResponse> pesquisar(String busca, String categoria, OrdemProduto ordem, int pagina, int tamanho) {
        return produtos.pesquisar(busca.strip(), categoria.strip(), PageRequest.of(pagina, tamanho, ordem.sort()))
                .map(ProdutoResponse::de);
    }

    public ProdutoResponse buscar(Long id) {
        return produtos.findByIdAndAtivoTrueAndCategoriaAtivoTrue(id)
                .map(ProdutoResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado"));
    }
}
