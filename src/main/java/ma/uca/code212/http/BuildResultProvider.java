package ma.uca.code212.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Fournisseur HTTP minimal pour les tests Pact (Chantier 02).
 * Expose GET /build-result/{project}/{revision}
 */
public class BuildResultProvider {

    private final HttpServer server;
    private final ObjectMapper mapper = new ObjectMapper();

    // Données de test injectables (pour simuler V2 validé)
    private String commit = "def456";
    private String buildNumber = "2";
    private boolean passed = true;

    public BuildResultProvider(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/build-result", exchange -> {
            try (exchange) {
                if (!"GET".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                var body = mapper.writeValueAsBytes(Map.of(
                    "commit", commit,
                    "buildNumber", buildNumber,
                    "passed", passed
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

    public void setCommit(String commit)           { this.commit = commit; }
    public void setBuildNumber(String buildNumber) { this.buildNumber = buildNumber; }
    public void setPassed(boolean passed)          { this.passed = passed; }
}
