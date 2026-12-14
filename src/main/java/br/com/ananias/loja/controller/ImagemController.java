package br.com.ananias.loja.controller;

import br.com.ananias.loja.model.Imagem;
import br.com.ananias.loja.service.ImagemService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
public class ImagemController {

    private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofDays(1)).cachePublic();
    private static final String POLITICA_DE_CONTEUDO = "default-src 'none'; style-src 'unsafe-inline'; sandbox";

    private final ImagemService service;

    public ImagemController(ImagemService service) {
        this.service = service;
    }

    @GetMapping("/imagens/{nome}")
    ResponseEntity<byte[]> buscar(@PathVariable String nome) {
        Imagem imagem = service.buscar(nome);
        return ResponseEntity.ok()
                .contentType(imagem.tipo())
                .cacheControl(CACHE)
                .header("Content-Security-Policy", POLITICA_DE_CONTEUDO)
                .eTag(imagem.etag())
                .body(imagem.conteudo());
    }
}
