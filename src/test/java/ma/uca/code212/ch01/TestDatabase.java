package ma.uca.code212.ch01;

import org.flywaydb.core.Flyway;
import org.postgresql.ds.PGSimpleDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * Utilitaire de base de données pour les tests d'intégration.
 * Utilise PostgreSQL lancé via docker run (port 5433) ou la variable PG_URL.
 * Compatible Windows + Docker Desktop sans dépendance au socket Unix.
 */
public final class TestDatabase {

    // Configurable via variable d'environnement pour Jenkins
    static final String PG_URL  = System.getenv().getOrDefault("TEST_PG_URL",  "jdbc:postgresql://host.docker.internal:5433/code212_test");
    static final String PG_USER = System.getenv().getOrDefault("TEST_PG_USER", "test");
    static final String PG_PASS = System.getenv().getOrDefault("TEST_PG_PASS", "test");

    private TestDatabase() {}

    public static DataSource dataSource() {
        var ds = new PGSimpleDataSource();
        ds.setUrl(PG_URL);
        ds.setUser(PG_USER);
        ds.setPassword(PG_PASS);
        return ds;
    }

    public static void migrate(DataSource ds) {
        Flyway.configure()
            .dataSource(ds)
            .locations("classpath:db/migration")
            .cleanDisabled(false)
            .load()
            .migrate();
    }

    public static void clean(DataSource ds) {
        Flyway.configure()
            .dataSource(ds)
            .cleanDisabled(false)
            .load()
            .clean();
    }

    /** Vérifie que la connexion est disponible avant de lancer les tests. */
    public static void checkConnection(DataSource ds) throws SQLException {
        try (var conn = ds.getConnection()) {
            if (!conn.isValid(5)) {
                throw new SQLException("Connexion PostgreSQL invalide sur " + PG_URL);
            }
        }
    }
}
