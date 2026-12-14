package br.com.ananias.loja.service;

import br.com.ananias.loja.dto.AvaliacaoResponse;
import br.com.ananias.loja.dto.InstitucionalResponse;
import br.com.ananias.loja.dto.InstitucionalResponse.Estatistica;
import br.com.ananias.loja.dto.InstitucionalResponse.Marca;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ConteudoMockService {

    private static final BigDecimal NOTA_MAXIMA = new BigDecimal("5.0");

    private static final List<AvaliacaoResponse> AVALIACOES = List.of(
            new AvaliacaoResponse(1L, "Sarah M.", NOTA_MAXIMA, true,
                    "I'm blown away by the quality and style of the clothes I received from Shop.co. "
                            + "From casual wear to elegant dresses, every piece I've bought has exceeded my expectations."),
            new AvaliacaoResponse(2L, "Alex K.", NOTA_MAXIMA, true,
                    "Finding clothes that align with my personal style used to be a challenge until I discovered Shop.co. "
                            + "The range of options they offer is truly remarkable, "
                            + "catering to a variety of tastes and occasions."),
            new AvaliacaoResponse(3L, "James L.", NOTA_MAXIMA, true,
                    "As someone who's always on the lookout for unique fashion pieces, "
                            + "I'm thrilled to have stumbled upon Shop.co. The selection of clothes is not only diverse "
                            + "but also on-point with the latest trends."),
            new AvaliacaoResponse(4L, "Mooen", NOTA_MAXIMA, true,
                    "As someone who's always on the lookout for unique fashion pieces, "
                            + "I'm thrilled to have stumbled upon Shop.co. The selection of clothes is not only diverse "
                            + "but also on-point with the latest trends."));

    private static final InstitucionalResponse INSTITUCIONAL = new InstitucionalResponse(
            List.of(
                    new Estatistica("200+", "International Brands"),
                    new Estatistica("2,000+", "High-Quality Products"),
                    new Estatistica("30,000+", "Happy Customers")),
            List.of(
                    new Marca("Versace", "/imagens/marcas/versace.svg"),
                    new Marca("Zara", null),
                    new Marca("Gucci", null),
                    new Marca("Prada", "/imagens/marcas/prada.svg"),
                    new Marca("Calvin Klein", "/imagens/marcas/calvin-klein.svg")));

    public List<AvaliacaoResponse> listarAvaliacoes() {
        return AVALIACOES;
    }

    public InstitucionalResponse buscarInstitucional() {
        return INSTITUCIONAL;
    }
}
