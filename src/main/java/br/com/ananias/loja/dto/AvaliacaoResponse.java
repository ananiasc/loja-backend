package br.com.ananias.loja.dto;

import java.math.BigDecimal;

public record AvaliacaoResponse(Long id, String autor, BigDecimal nota, boolean verificado, String texto) {
}
