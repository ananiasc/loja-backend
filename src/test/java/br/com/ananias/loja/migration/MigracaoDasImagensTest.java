package br.com.ananias.loja.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MigracaoDasImagensTest {

    private static final String BASE = "http://armazenamento:9000/fotos/";

    private SingleConnectionDataSource banco;
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepararBancoNaV3() {
        banco = new SingleConnectionDataSource(
                "jdbc:h2:mem:migracao;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", "sa", "", true);
        jdbc = new JdbcTemplate(banco);
        flyway("http://armazenamento:9000").target("3").load().migrate();
    }

    @AfterEach
    void encerrar() {
        banco.destroy();
    }

    @Test
    void trocaOCaminhoLocalPelaUrlDoObjeto() {
        flyway("http://armazenamento:9000").target("4").load().migrate();

        assertThat(jdbc.queryForList("select imagem_url from produto order by id", String.class))
                .hasSize(8)
                .allMatch(url -> url.matches(BASE + "[a-z0-9-]+\\.avif"))
                .contains(BASE + "skinny-fit-jeans.avif");
        assertThat(jdbc.queryForList("select imagem_url from estilo order by ordem", String.class))
                .containsExactly(
                        BASE + "casual.avif", BASE + "formal.avif", BASE + "party.avif", BASE + "gym.avif");
    }

    @Test
    void preservaOQueNaoEraCaminhoLocal() {
        jdbc.update("update produto set imagem_url = null where nome = 'Skinny Fit Jeans'");
        jdbc.update("update estilo set imagem_url = 'https://outro/imagens/casual.avif' where slug = 'casual'");

        flyway("http://armazenamento:9000").target("4").load().migrate();

        assertThat(jdbc.queryForObject(
                "select imagem_url from produto where nome = 'Skinny Fit Jeans'", String.class)).isNull();
        assertThat(jdbc.queryForObject("select imagem_url from estilo where slug = 'casual'", String.class))
                .isEqualTo("https://outro/imagens/casual.avif");
    }

    @Test
    void aceitaEnderecoComBarraNoFim() {
        flyway("http://armazenamento:9000/").target("4").load().migrate();

        assertThat(jdbc.queryForObject("select imagem_url from estilo where slug = 'gym'", String.class))
                .isEqualTo(BASE + "gym.avif");
    }

    private FluentConfiguration flyway(String endpoint) {
        return Flyway.configure()
                .dataSource(banco)
                .placeholders(Map.of("imagens-endpoint", endpoint, "imagens-bucket", "fotos"));
    }
}
