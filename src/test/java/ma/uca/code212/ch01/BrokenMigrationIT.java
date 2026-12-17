package ma.uca.code212.ch01;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Démontre qu'une migration Flyway défectueuse bloque la CI.
 * Preuve attendue : rapport de test ROUGE.
 * Utilise PostgreSQL local (port 5433).
 */
class BrokenMigrationIT {

    @Test
    void migrationDefectueuseBloqueLeStartup() throws Exception {
        var ds = TestDatabase.dataSource();
        TestDatabase.checkConnection(ds);

        // Nettoyer d'abord pour repartir de zéro
        Flyway.configure()
            .dataSource(ds)
            .cleanDisabled(false)
            .load()
            .clean();

        // La migration défectueuse doit provoquer une exception Flyway
        assertThrows(Exception.class, () ->
            Flyway.configure()
                .dataSource(ds)
                .locations("classpath:db/migration", "classpath:db/migration-broken")
                .cleanDisabled(false)
                .load()
                .migrate(),
            "Une migration SQL invalide doit bloquer Flyway et donc la CI"
        );
    }
}
