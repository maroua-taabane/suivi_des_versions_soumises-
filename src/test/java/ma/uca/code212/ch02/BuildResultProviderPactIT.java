package ma.uca.code212.ch02;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import ma.uca.code212.http.BuildResultProvider;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Chantier 02 – Fournisseur Pact.
 * Vérifie que le serveur HTTP respecte le contrat généré par le consommateur.
 */
@Provider("BuildResultProvider")
@PactFolder("target/pacts")
class BuildResultProviderPactIT {

    static BuildResultProvider provider;

    @BeforeAll
    static void startProvider() throws Exception {
        provider = new BuildResultProvider(0);
        provider.start();
    }

    @AfterAll
    static void stopProvider() {
        if (provider != null) provider.stop();
    }

    @BeforeEach
    void setupTarget(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("127.0.0.1", provider.getPort()));
    }

    @State("V2 build exists and passed")
    void v2BuildState() {
        provider.setCommit("def456");
        provider.setBuildNumber("2");
        provider.setPassed(true);
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifierContrat(PactVerificationContext context) {
        context.verifyInteraction();
    }
}
