package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.AvaliacaoResponse;
import br.com.ananias.loja.dto.InstitucionalResponse;

import java.util.List;

public interface ConteudoMockService {

    List<AvaliacaoResponse> listarAvaliacoes();

    InstitucionalResponse buscarInstitucional();
}
