package br.com.ananias.loja.controller;

import br.com.ananias.loja.dto.CategoriaResponse;
import br.com.ananias.loja.dto.ProdutoResponse;
import br.com.ananias.loja.dto.SemCaracteresDeControle;
import br.com.ananias.loja.model.OrdemProduto;
import br.com.ananias.loja.service.CatalogoService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoService service;

    public CatalogoController(CatalogoService service) {
        this.service = service;
    }

    @GetMapping("/categorias")
    List<CategoriaResponse> listarCategorias() {
        return service.listarCategorias();
    }

    @GetMapping("/produtos")
    PagedModel<ProdutoResponse> pesquisar(
            @RequestParam(defaultValue = "") @Size(max = 100) @SemCaracteresDeControle String busca,
            @RequestParam(defaultValue = "") @SemCaracteresDeControle String categoria,
            @RequestParam(defaultValue = "NOME") OrdemProduto ordem,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return new PagedModel<>(service.pesquisar(busca, categoria, ordem, pagina, tamanho));
    }

    @GetMapping("/produtos/{id}")
    ProdutoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }
}
