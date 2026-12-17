package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.OrdemProduto;
import br.com.ananias.loja.repository.CategoriaRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import br.com.ananias.loja.service.CatalogoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogoServiceImpl implements CatalogoService {

    private final ProdutoRepository produtos;
    private final CategoriaRepository categorias;

    public CatalogoServiceImpl(ProdutoRepository produtos, CategoriaRepository categorias) {
        this.produtos = produtos;
        this.categorias = categorias;
    }

    @Override
    public List<CategoriaResponse> listarCategorias() {
        return categorias.findByAtivoTrue(Sort.by("nome")).stream()
                .map(CategoriaResponse::de)
                .toList();
    }

    @Override
    public Page<ProdutoResponse> pesquisar(String busca, String categoria, OrdemProduto ordem, int pagina, int tamanho) {
        return produtos.pesquisar(busca.strip(), categoria.strip(), PageRequest.of(pagina, tamanho, ordem.sort()))
                .map(ProdutoResponse::de);
    }

    @Override
    public ProdutoResponse buscar(Long id) {
        return produtos.findByIdAndAtivoTrueAndCategoriaAtivoTrue(id)
                .map(ProdutoResponse::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado"));
    }
}
