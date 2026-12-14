package br.com.ananias.loja.dto;

import br.com.ananias.loja.model.Secao;
import br.com.ananias.loja.model.TipoSecao;

public record SecaoResponse(String slug, String titulo, TipoSecao tipo) {

    public static SecaoResponse de(Secao secao) {
        return new SecaoResponse(secao.getSlug(), secao.getTitulo(), secao.getTipo());
    }
}
