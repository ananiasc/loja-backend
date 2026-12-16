package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.EstiloResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.dto.SecaoResponse;
import br.com.ananias.loja.exception.RecursoNaoEncontradoException;
import br.com.ananias.loja.model.Secao;
import br.com.ananias.loja.model.TipoSecao;
import br.com.ananias.loja.repository.EstiloRepository;
import br.com.ananias.loja.repository.ProdutoRepository;
import br.com.ananias.loja.repository.SecaoRepository;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HomepageService {

    private final SecaoRepository secoes;
    private final ProdutoRepository produtos;
    private final EstiloRepository estilos;

    public HomepageService(SecaoRepository secoes, ProdutoRepository produtos, EstiloRepository estilos) {
        this.secoes = secoes;
        this.produtos = produtos;
        this.estilos = estilos;
    }

    public List<SecaoResponse> listarSecoes() {
        return secoes.findByAtivaTrueOrderByOrdemAscIdAsc().stream()
                .map(SecaoResponse::de)
                .toList();
    }

    public List<ProdutoResponse> listarProdutos(String slug, int limite) {
        Secao secao = secoes.findBySlugAndTipoAndAtivaTrue(slug, TipoSecao.PRODUTOS)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Seção não encontrada"));
        return produtos.listarDaSecao(secao.getId(), Limit.of(limite)).stream()
                .map(ProdutoResponse::de)
                .toList();
    }

    public List<EstiloResponse> listarEstilos() {
        return estilos.findByAtivoTrueOrderByOrdemAscIdAsc().stream()
                .map(EstiloResponse::de)
                .toList();
    }
}
