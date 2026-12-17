package ma.uca.code212.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;

/**
 * Fournisseur HTTP CASSÉ pour démonstration Chantier 02.
 * Le champ "commit" est volontairement absent → Pact doit échouer.
 */
public class BuildResultProviderBroken {

    private final HttpServer server;
    private final ObjectMapper mapper = new ObjectMapper();

    public BuildResultProviderBroken(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/build-result", exchange -> {
            try (exchange) {
                if (!"GET".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                // "commit" intentionnellement absent
                var body = mapper.writeValueAsBytes(Map.of(
                    "buildNumber", "2",
                    "passed", true
                ));
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
    }

    public void start() { server.start(); }
    public void stop()  { server.stop(0); }
    public int getPort() { return server.getAddress().getPort(); }
}
