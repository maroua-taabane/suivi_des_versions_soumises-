-- V1: Création de la table de suivi des soumissions de build
CREATE TABLE build_submissions (
    id            BIGSERIAL PRIMARY KEY,
    project       VARCHAR(100) NOT NULL,
    revision      VARCHAR(40)  NOT NULL,  -- SHA Git
    build_number  VARCHAR(20)  NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'VERIFYING',
    passed        BOOLEAN      NOT NULL DEFAULT FALSE,
    docker_digest VARCHAR(100),           -- sha256:... après push
    submitted_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_project_revision UNIQUE (project, revision)
);

CREATE INDEX idx_submissions_project ON build_submissions(project);
CREATE INDEX idx_submissions_status  ON build_submissions(status);
