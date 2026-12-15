package br.com.ananias.loja.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MigracaoDoConteudoEmPortuguesTest {

    private static final String IDENTIFICADORES_DO_PRODUTO =
            "select id || '|' || preco || '|' || coalesce(preco_original, 0) || '|' || imagem_url || '|' || categoria_id"
                    + " from produto order by id";

    private SingleConnectionDataSource banco;
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepararBancoNaV4() {
        banco = new SingleConnectionDataSource(
                "jdbc:h2:mem:traducao;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", "sa", "", true);
        jdbc = new JdbcTemplate(banco);
        flyway().target("4").load().migrate();
    }

    @AfterEach
    void encerrar() {
        banco.destroy();
    }

    @Test
    void traduzOsTextosDaLoja() {
        flyway().target("5").load().migrate();

        assertThat(jdbc.queryForList("select nome from categoria order by slug", String.class))
                .containsExactly("Calças jeans", "Camisas", "Bermudas", "Camisetas");
        assertThat(jdbc.queryForList("select titulo from secao order by ordem", String.class))
                .containsExactly("Novidades", "Mais vendidos", "Encontre seu estilo", "Clientes satisfeitos");
        assertThat(jdbc.queryForList("select nome from estilo order by ordem", String.class))
                .containsExactly("Casual", "Social", "Festa", "Academia");
        assertThat(jdbc.queryForList("select nome from produto order by id", String.class))
                .containsExactly(
                        "Camiseta com detalhes em faixa", "Calça jeans skinny", "Camisa xadrez",
                        "Camiseta com mangas listradas", "Camisa com listras verticais", "Camiseta estampada Courage",
                        "Bermuda jeans de caimento solto", "Calça jeans skinny desbotada");
        assertThat(jdbc.queryForList("select descricao from produto", String.class))
                .hasSize(8)
                .noneMatch(descricao -> descricao.matches(".*\\b(with|and|the|for)\\b.*"));
    }

    @Test
    void preservaOsIdentificadores() {
        List<String> produtosAntes = jdbc.queryForList(IDENTIFICADORES_DO_PRODUTO, String.class);
        List<String> slugsAntes = slugs();

        flyway().target("5").load().migrate();

        assertThat(jdbc.queryForList(IDENTIFICADORES_DO_PRODUTO, String.class)).isEqualTo(produtosAntes);
        assertThat(slugs()).isEqualTo(slugsAntes);
        assertThat(jdbc.queryForList("select imagem_url from estilo order by ordem", String.class))
                .allMatch(url -> url.startsWith("http://armazenamento:9000/fotos/"));
    }

    private List<String> slugs() {
        return jdbc.queryForList("""
                select 'categoria:' || id || ':' || slug from categoria
                union all select 'secao:' || id || ':' || slug || ':' || tipo || ':' || ordem from secao
                union all select 'estilo:' || id || ':' || slug || ':' || ordem from estilo
                order by 1
                """, String.class);
    }

    private FluentConfiguration flyway() {
        return Flyway.configure()
                .dataSource(banco)
                .placeholders(Map.of("imagens-endpoint", "http://armazenamento:9000", "imagens-bucket", "fotos"));
    }
}
