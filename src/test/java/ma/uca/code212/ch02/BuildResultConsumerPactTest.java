package ma.uca.code212.ch02;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Chantier 02 – Consommateur Pact (API V4).
 * Contrat GET /build-result : commit, buildNumber, passed.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "BuildResultProvider")
class BuildResultConsumerPactTest {

    @Pact(consumer = "PromotionService", provider = "BuildResultProvider")
    public V4Pact buildResultContrat(PactBuilder builder) {
        return builder
            .usingLegacyDsl()
            .given("V2 build exists and passed")
            .uponReceiving("GET build result for V2")
                .path("/build-result")
                .method("GET")
            .willRespondWith()
                .status(200)
                .headers(java.util.Map.of("Content-Type", "application/json"))
                .body("""
                    {
                      "commit": "def456",
                      "buildNumber": "2",
                      "passed": true
                    }
                    """)
            .toPact(V4Pact.class);
    }

    @Test
    @PactTestFor(pactMethod = "buildResultContrat")
    void consommateurReceitLesChampsBuildResult(MockServer mockServer)
        throws IOException, InterruptedException {
        var response = get(mockServer, "/build-result");
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("commit"));
        assertTrue(response.body().contains("buildNumber"));
        assertTrue(response.body().contains("passed"));
    }

    @Test
    @PactTestFor(pactMethod = "buildResultContrat")
    void refuseUnSHADifferentDeCeluiDeLaSoumission(MockServer mockServer)
        throws IOException, InterruptedException {
        var response = get(mockServer, "/build-result");
        String body = response.body();
        assertTrue(body.contains("def456"),
            "Le commit retourne doit etre def456 (SHA de V2)");
        assertFalse(body.contains("abc123"),
            "Le SHA de V1 ne doit pas apparaitre dans le resultat de V2");
    }

    private HttpResponse<String> get(MockServer mockServer, String path)
        throws IOException, InterruptedException {
        return HttpClient.newHttpClient().send(
            HttpRequest.newBuilder()
                .uri(URI.create(mockServer.getUrl() + path))
                .GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }
}
