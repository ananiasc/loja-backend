package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.model.OrdemProduto;
import org.springframework.data.domain.Page;

import java.util.List;

public interface CatalogoService {

    List<CategoriaResponse> listarCategorias();

    Page<ProdutoResponse> pesquisar(String busca, String categoria, OrdemProduto ordem, int pagina, int tamanho);

    ProdutoResponse buscar(Long id);
}
