package ma.uca.code212;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Version dégradée de l'application – ajoute une latence artificielle sur /health.
 * Utilisée pour le Chantier 05 (comparaison stable vs dégradée).
 */
public final class ApplicationDegraded {

    private static final long LATENCY_MS = Long.parseLong(
        System.getenv().getOrDefault("SIMULATE_LATENCY_MS", "3000")
    );

    private ApplicationDegraded() {}

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);

        var server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", exchange -> {
            try (exchange) {
                // Latence artificielle
                if (LATENCY_MS > 0) {
                    try { Thread.sleep(LATENCY_MS); } catch (InterruptedException ignored) {}
                }
                byte[] body = "ok\n".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.createContext("/materiels", exchange -> {
            try (exchange) {
                byte[] body = "CAM-01 Camera\nVR-01 Casque VR\n3D-01 Imprimante 3D\n"
                    .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        System.out.println("Code 212 DEGRADED (latency=" + LATENCY_MS + "ms) : http://0.0.0.0:" + port);
    }
}
