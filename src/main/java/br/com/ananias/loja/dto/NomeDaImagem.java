package br.com.ananias.loja.dto;

final class NomeDaImagem {

    private NomeDaImagem() {
    }

    static String de(String url) {
        return url == null ? null : url.substring(url.lastIndexOf('/') + 1);
    }
}
