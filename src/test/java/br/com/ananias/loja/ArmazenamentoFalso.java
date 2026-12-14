package br.com.ananias.loja;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ArmazenamentoFalso implements AutoCloseable {

    public static final String BUCKET = "bucket-de-teste";
    public static final String ETAG = "\"etag-de-teste\"";
    public static final byte[] CONTEUDO = "conteudo-da-imagem".getBytes(StandardCharsets.UTF_8);

    private final HttpServer servidor;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public ArmazenamentoFalso() {
        try {
            servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException erro) {
            throw new UncheckedIOException(erro);
        }
        servidor.setExecutor(executor);
        servidor.createContext("/", this::responder);
        servidor.start();
    }

    public String endpoint() {
        return "http://localhost:" + servidor.getAddress().getPort();
    }

    @Override
    public void close() {
        servidor.stop(0);
        executor.shutdownNow();
    }

    private void responder(HttpExchange troca) throws IOException {
        try (troca) {
            switch (troca.getRequestURI().getPath()) {
                case "/" + BUCKET + "/foto.avif" -> enviarImagem(troca, "image/avif");
                case "/" + BUCKET + "/marca.svg" -> enviarImagem(troca, "image/svg+xml");
                case "/" + BUCKET + "/negada.avif" -> enviarErro(troca, 403, "AccessDenied");
                case "/" + BUCKET + "/sem-bucket.avif" -> enviarErro(troca, 404, "NoSuchBucket");
                case "/" + BUCKET + "/lenta.avif" -> {
                    esperar();
                    enviarImagem(troca, "image/avif");
                }
                default -> enviarErro(troca, 404, "NoSuchKey");
            }
        }
    }

    private static void enviarImagem(HttpExchange troca, String tipo) throws IOException {
        troca.getResponseHeaders().set("Content-Type", tipo);
        troca.getResponseHeaders().set("ETag", ETAG);
        troca.sendResponseHeaders(200, CONTEUDO.length);
        troca.getResponseBody().write(CONTEUDO);
    }

    private static void enviarErro(HttpExchange troca, int status, String codigo) throws IOException {
        byte[] corpo = "<Error><Code>%s</Code><Message>detalhe-interno</Message></Error>"
                .formatted(codigo).getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", "application/xml");
        troca.sendResponseHeaders(status, corpo.length);
        troca.getResponseBody().write(corpo);
    }

    private static void esperar() {
        try {
            Thread.sleep(30_000);
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
        }
    }
}
