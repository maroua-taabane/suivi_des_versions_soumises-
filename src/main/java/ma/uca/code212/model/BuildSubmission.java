package ma.uca.code212.model;

import java.time.Instant;

/**
 * Représente une soumission de version (commit + build + résultat).
 * project/revision est unique (contrainte DB).
 */
public record BuildSubmission(
    Long id,
    String project,
    String revision,      // SHA Git
    String buildNumber,
    BuildStatus status,
    boolean passed,
    String dockerDigest,  // sha256:... après push image
    Instant submittedAt
) {
    public BuildSubmission withStatus(BuildStatus newStatus) {
        return new BuildSubmission(id, project, revision, buildNumber,
            newStatus, passed, dockerDigest, submittedAt);
    }

    public BuildSubmission withDigest(String digest) {
        return new BuildSubmission(id, project, revision, buildNumber,
            status, passed, digest, submittedAt);
    }
}
