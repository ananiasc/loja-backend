package br.com.ananias.loja.model;

public record Imagem(byte[] conteudo, String tipo, String etag) {
}
