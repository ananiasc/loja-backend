package br.com.ananias.loja.controller;

import br.com.ananias.loja.dto.AvaliacaoResponse;
import br.com.ananias.loja.dto.EstiloResponse;
import br.com.ananias.loja.dto.InstitucionalResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.dto.SecaoResponse;
import br.com.ananias.loja.dto.SemCaracteresDeControle;
import br.com.ananias.loja.service.ConteudoMockService;
import br.com.ananias.loja.service.HomepageService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class HomepageController {

    private final HomepageService homepage;
    private final ConteudoMockService conteudo;

    public HomepageController(HomepageService homepage, ConteudoMockService conteudo) {
        this.homepage = homepage;
        this.conteudo = conteudo;
    }

    @GetMapping("/secoes")
    List<SecaoResponse> listarSecoes() {
        return homepage.listarSecoes();
    }

    @GetMapping("/secoes/{slug}/produtos")
    List<ProdutoResponse> listarProdutos(
            @PathVariable @SemCaracteresDeControle String slug,
            @RequestParam(defaultValue = "4") @Min(1) @Max(20) int limite) {
        return homepage.listarProdutos(slug, limite);
    }

    @GetMapping("/estilos")
    List<EstiloResponse> listarEstilos() {
        return homepage.listarEstilos();
    }

    @GetMapping("/avaliacoes")
    List<AvaliacaoResponse> listarAvaliacoes() {
        return conteudo.listarAvaliacoes();
    }

    @GetMapping("/institucional")
    InstitucionalResponse buscarInstitucional() {
        return conteudo.buscarInstitucional();
    }
}
