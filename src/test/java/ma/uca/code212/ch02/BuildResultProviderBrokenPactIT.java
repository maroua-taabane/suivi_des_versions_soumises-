package ma.uca.code212.ch02;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import ma.uca.code212.http.BuildResultProviderBroken;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Chantier 02 – Démonstration ROUGE.
 * Le fournisseur cassé (sans champ "commit") doit faire échouer la vérification Pact.
 * Ce test est annoté @Disabled en production – à activer manuellement pour la démo.
 */
@Provider("BuildResultProvider")
@PactFolder("target/pacts")
@Disabled("Démonstration manuelle : active ce test pour montrer l'échec Pact (champ commit absent)")
class BuildResultProviderBrokenPactIT {

    static BuildResultProviderBroken brokenProvider;

    @BeforeAll
    static void startBrokenProvider() throws Exception {
        brokenProvider = new BuildResultProviderBroken(0);
        brokenProvider.start();
    }

    @AfterAll
    static void stopBrokenProvider() {
        if (brokenProvider != null) brokenProvider.stop();
    }

    @BeforeEach
    void setupTarget(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("127.0.0.1", brokenProvider.getPort()));
    }

    @State("V2 build exists and passed")
    void v2BuildState() {
        // Le fournisseur cassé ne retourne pas "commit" → Pact doit détecter l'écart
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifierContratCasse(PactVerificationContext context) {
        // Cette vérification DOIT échouer car "commit" est absent
        assertThrows(AssertionError.class, () -> context.verifyInteraction(),
            "La verification Pact doit echouer : champ 'commit' absent du fournisseur");
    }
}
