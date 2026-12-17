package ma.uca.code212.repository;

import ma.uca.code212.model.BuildStatus;
import ma.uca.code212.model.BuildSubmission;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SubmissionRepository {

    private final DataSource dataSource;

    public SubmissionRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public BuildSubmission save(BuildSubmission s) throws SQLException {
        String sql = """
            INSERT INTO build_submissions
              (project, revision, build_number, status, passed, docker_digest, submitted_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.project());
            ps.setString(2, s.revision());
            ps.setString(3, s.buildNumber());
            ps.setString(4, s.status().name());
            ps.setBoolean(5, s.passed());
            ps.setString(6, s.dockerDigest());
            ps.setTimestamp(7, Timestamp.from(
                s.submittedAt() != null ? s.submittedAt() : Instant.now()));
            var rs = ps.executeQuery();
            rs.next();
            long id = rs.getLong(1);
            return new BuildSubmission(id, s.project(), s.revision(), s.buildNumber(),
                s.status(), s.passed(), s.dockerDigest(),
                s.submittedAt() != null ? s.submittedAt() : Instant.now());
        }
    }

    public Optional<BuildSubmission> findByProjectAndRevision(String project, String revision)
        throws SQLException {
        String sql = """
            SELECT id, project, revision, build_number, status, passed, docker_digest, submitted_at
            FROM build_submissions WHERE project = ? AND revision = ?
            """;
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setString(1, project);
            ps.setString(2, revision);
            var rs = ps.executeQuery();
            if (rs.next()) return Optional.of(map(rs));
            return Optional.empty();
        }
    }

    public List<BuildSubmission> findAll() throws SQLException {
        String sql = """
            SELECT id, project, revision, build_number, status, passed, docker_digest, submitted_at
            FROM build_submissions ORDER BY submitted_at
            """;
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement(sql);
             var rs = ps.executeQuery()) {
            var list = new ArrayList<BuildSubmission>();
            while (rs.next()) list.add(map(rs));
            return list;
        }
    }

    public int updateStatus(String project, String revision, BuildStatus status)
        throws SQLException {
        String sql = "UPDATE build_submissions SET status = ? WHERE project = ? AND revision = ?";
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, project);
            ps.setString(3, revision);
            return ps.executeUpdate();
        }
    }

    public int updateDigest(String project, String revision, String digest) throws SQLException {
        String sql = "UPDATE build_submissions SET docker_digest = ? WHERE project = ? AND revision = ?";
        try (var conn = dataSource.getConnection();
             var ps = conn.prepareStatement(sql)) {
            ps.setString(1, digest);
            ps.setString(2, project);
            ps.setString(3, revision);
            return ps.executeUpdate();
        }
    }

    private BuildSubmission map(ResultSet rs) throws SQLException {
        return new BuildSubmission(
            rs.getLong("id"),
            rs.getString("project"),
            rs.getString("revision"),
            rs.getString("build_number"),
            BuildStatus.valueOf(rs.getString("status")),
            rs.getBoolean("passed"),
            rs.getString("docker_digest"),
            rs.getTimestamp("submitted_at").toInstant()
        );
    }
}
