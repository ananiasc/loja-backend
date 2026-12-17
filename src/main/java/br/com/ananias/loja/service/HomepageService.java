package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.EstiloResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.dto.SecaoResponse;

import java.util.List;

public interface HomepageService {

    List<SecaoResponse> listarSecoes();

    List<ProdutoResponse> listarProdutos(String slug, int limite);

    List<EstiloResponse> listarEstilos();
}
