package br.com.ananias.loja.model;

import org.springframework.http.MediaType;

public record Imagem(byte[] conteudo, MediaType tipo, String etag) {
}
