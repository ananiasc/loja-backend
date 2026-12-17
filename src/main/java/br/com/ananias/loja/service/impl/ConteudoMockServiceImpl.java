package br.com.ananias.loja.service.impl;

import br.com.ananias.loja.dto.AvaliacaoResponse;
import br.com.ananias.loja.dto.InstitucionalResponse;
import br.com.ananias.loja.dto.InstitucionalResponse.Estatistica;
import br.com.ananias.loja.dto.InstitucionalResponse.Marca;
import br.com.ananias.loja.service.ConteudoMockService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ConteudoMockServiceImpl implements ConteudoMockService {

    private static final BigDecimal NOTA_MAXIMA = new BigDecimal("5.0");

    private static final List<AvaliacaoResponse> AVALIACOES = List.of(
            new AvaliacaoResponse(1L, "Sarah M.", NOTA_MAXIMA, true,
                    "Fiquei impressionada com a qualidade e o estilo das roupas que recebi da Shop.co. "
                            + "Das peças casuais aos vestidos elegantes, tudo o que comprei superou as minhas expectativas."),
            new AvaliacaoResponse(2L, "Alex K.", NOTA_MAXIMA, true,
                    "Encontrar roupas que combinam com o meu estilo era um desafio até eu conhecer a Shop.co. "
                            + "A variedade de opções é impressionante "
                            + "e atende a todos os gostos e ocasiões."),
            new AvaliacaoResponse(3L, "James L.", NOTA_MAXIMA, true,
                    "Sempre procuro peças diferentes e fiquei muito feliz por ter encontrado a Shop.co. "
                            + "A seleção de roupas, além de variada, "
                            + "está sempre alinhada com as últimas tendências."),
            new AvaliacaoResponse(4L, "Mooen", NOTA_MAXIMA, true,
                    "Sempre procuro peças diferentes e fiquei muito feliz por ter encontrado a Shop.co. "
                            + "A seleção de roupas, além de variada, "
                            + "está sempre alinhada com as últimas tendências."));

    private static final InstitucionalResponse INSTITUCIONAL = new InstitucionalResponse(
            List.of(
                    new Estatistica("200+", "Marcas internacionais"),
                    new Estatistica("2.000+", "Produtos de alta qualidade"),
                    new Estatistica("30.000+", "Clientes satisfeitos")),
            List.of(
                    new Marca("Versace", "versace.svg"),
                    new Marca("Zara", null),
                    new Marca("Gucci", null),
                    new Marca("Prada", "prada.svg"),
                    new Marca("Calvin Klein", "calvin-klein.svg")));

    @Override
    public List<AvaliacaoResponse> listarAvaliacoes() {
        return AVALIACOES;
    }

    @Override
    public InstitucionalResponse buscarInstitucional() {
        return INSTITUCIONAL;
    }
}
