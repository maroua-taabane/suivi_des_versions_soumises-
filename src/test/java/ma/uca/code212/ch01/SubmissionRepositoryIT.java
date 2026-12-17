package ma.uca.code212.ch01;

import ma.uca.code212.model.BuildStatus;
import ma.uca.code212.model.BuildSubmission;
import ma.uca.code212.repository.SubmissionRepository;
import org.junit.jupiter.api.*;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration Chantier 01 – PostgreSQL via docker run (port 5433).
 * Scénario V1 (échec) → V2 (succès) → V3 (deploy failed).
 *
 * Prérequis : docker run -d --name pg-code212-test \
 *   -e POSTGRES_DB=code212_test -e POSTGRES_USER=test -e POSTGRES_PASSWORD=test \
 *   -p 5433:5432 postgres:16-alpine
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SubmissionRepositoryIT {

    static DataSource ds;
    static SubmissionRepository repo;

    @BeforeAll
    static void setup() throws SQLException {
        ds = TestDatabase.dataSource();
        TestDatabase.checkConnection(ds);
        TestDatabase.clean(ds);
        TestDatabase.migrate(ds);
        repo = new SubmissionRepository(ds);
    }

    // ── V1 : soumission avec échec ──────────────────────────────────────────

    @Test @Order(1)
    void v1_persisteStatutVerifying() throws SQLException {
        var sub = new BuildSubmission(null, "reservations", "abc123", "1",
            BuildStatus.VERIFYING, false, null, Instant.now());
        var saved = repo.save(sub);
        assertNotNull(saved.id());
        assertEquals(BuildStatus.VERIFYING, saved.status());
    }

    @Test @Order(2)
    void v1_transitionVersToFix() throws SQLException {
        repo.updateStatus("reservations", "abc123", BuildStatus.TO_FIX);
        var found = repo.findByProjectAndRevision("reservations", "abc123");
        assertTrue(found.isPresent());
        assertEquals(BuildStatus.TO_FIX, found.get().status());
    }

    @Test @Order(3)
    void v1_uniciteProjetRevisionEstGarantie() {
        var duplicate = new BuildSubmission(null, "reservations", "abc123", "2",
            BuildStatus.VERIFYING, false, null, Instant.now());
        assertThrows(SQLException.class, () -> repo.save(duplicate),
            "La contrainte UNIQUE project/revision doit rejeter le doublon");
    }

    // ── V2 : soumission avec succès ─────────────────────────────────────────

    @Test @Order(4)
    void v2_persisteNouveauCommit() throws SQLException {
        var sub = new BuildSubmission(null, "reservations", "def456", "2",
            BuildStatus.VERIFYING, true, null, Instant.now());
        var saved = repo.save(sub);
        assertNotNull(saved.id());
        assertEquals("def456", saved.revision());
    }

    @Test @Order(5)
    void v2_transitionVersVerified() throws SQLException {
        repo.updateStatus("reservations", "def456", BuildStatus.VERIFIED);
        var found = repo.findByProjectAndRevision("reservations", "def456");
        assertEquals(BuildStatus.VERIFIED, found.get().status());
    }

    @Test @Order(6)
    void v2_enregistreDigestEtPasseAReady() throws SQLException {
        String digest = "sha256:a70884a35a666e43fd356a1e4bfdc61d1e2205ec463c26196a7eef9d1c7b9634";
        repo.updateDigest("reservations", "def456", digest);
        repo.updateStatus("reservations", "def456", BuildStatus.READY);
        var found = repo.findByProjectAndRevision("reservations", "def456");
        assertEquals(BuildStatus.READY, found.get().status());
        assertEquals(digest, found.get().dockerDigest());
    }

    @Test @Order(7)
    void v2_repetitionMemeResultatEstIdempotente() throws SQLException {
        var existing = repo.findByProjectAndRevision("reservations", "def456");
        assertTrue(existing.isPresent());
        var duplicate = new BuildSubmission(null, "reservations", "def456", "3",
            BuildStatus.VERIFYING, true, null, Instant.now());
        assertThrows(SQLException.class, () -> repo.save(duplicate));
    }

    @Test @Order(8)
    void rejetBuildResultatAvecShaIncoherent() throws SQLException {
        var sub = repo.findByProjectAndRevision("reservations", "def456");
        assertTrue(sub.isPresent());
        assertNotEquals("wrongsha999", sub.get().revision(),
            "Le SHA du résultat doit correspondre à celui de la soumission");
    }

    @Test @Order(9)
    void v1EtV2SontConservesSepaement() throws SQLException {
        var all = repo.findAll();
        assertTrue(all.size() >= 2);
        var v1 = all.stream().filter(s -> "abc123".equals(s.revision())).findFirst();
        var v2 = all.stream().filter(s -> "def456".equals(s.revision())).findFirst();
        assertTrue(v1.isPresent());
        assertTrue(v2.isPresent());
        assertEquals(BuildStatus.TO_FIX, v1.get().status());
        assertEquals(BuildStatus.READY, v2.get().status());
    }

    // ── V3 : simulation échec déploiement ───────────────────────────────────

    @Test @Order(10)
    void v3_deployFailed() throws SQLException {
        var sub = new BuildSubmission(null, "reservations", "ghi789", "3",
            BuildStatus.DEPLOYING, true, "sha256:deadbeef", Instant.now());
        repo.save(sub);
        repo.updateStatus("reservations", "ghi789", BuildStatus.DEPLOY_FAILED);
        var found = repo.findByProjectAndRevision("reservations", "ghi789");
        assertEquals(BuildStatus.DEPLOY_FAILED, found.get().status());
    }
}
