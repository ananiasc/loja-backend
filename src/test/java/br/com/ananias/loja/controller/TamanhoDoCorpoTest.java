package br.com.ananias.loja.controller;

import br.com.ananias.loja.support.PostgresDeTeste;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresDeTeste.class)
class TamanhoDoCorpoTest {

    private static final int TAMANHO_MAXIMO = 16 * 1024;
    private static final String JSON = "application/json";

    @LocalServerPort
    private int porta;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aceitaCorpoNoLimiteERecusaAcimaDele(boolean comTamanhoInformado) throws Exception {
        assertThat(enviar(corpo(TAMANHO_MAXIMO), comTamanhoInformado, JSON).statusCode()).isEqualTo(401);

        HttpResponse<String> recusada = enviar(corpo(TAMANHO_MAXIMO + 1), comTamanhoInformado, JSON);

        assertThat(recusada.statusCode()).isEqualTo(413);
        assertThat(recusada.body()).contains("O corpo da requisição é grande demais");
        assertThat(recusada.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(recusada.headers().firstValue("Access-Control-Allow-Origin")).hasValue("http://localhost:4200");
    }

    @Test
    void recusaOutrosFormatosSemErroInterno() throws Exception {
        byte[] partes = "--x\r\nContent-Disposition: form-data; name=\"email\"\r\n\r\na\r\n--x--\r\n".getBytes();

        assertThat(enviar(partes, true, "multipart/form-data; boundary=x").statusCode()).isEqualTo(415);
        assertThat(enviar("email=a&senha=b".getBytes(), true, "application/x-www-form-urlencoded").statusCode())
                .isEqualTo(415);
    }

    private HttpResponse<String> enviar(byte[] corpo, boolean comTamanhoInformado, String tipo)
            throws IOException, InterruptedException {
        BodyPublisher conteudo = comTamanhoInformado
                ? BodyPublishers.ofByteArray(corpo)
                : BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(corpo));
        HttpRequest pedido = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + porta + "/api/autenticacao/login"))
                .header("Content-Type", tipo)
                .header("Origin", "http://localhost:4200")
                .POST(conteudo)
                .build();
        try (HttpClient cliente = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            return cliente.send(pedido, BodyHandlers.ofString());
        }
    }

    private static byte[] corpo(int tamanho) {
        String json = "{\"email\": \"tamanho@loja.com\", \"senha\": \"senha-errada\"}";
        return (json + " ".repeat(tamanho - json.length())).getBytes();
    }
}
