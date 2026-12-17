-- V2: Table product_labels – lien SHA + digest approuvé
CREATE TABLE product_labels (
    id            BIGSERIAL PRIMARY KEY,
    project       VARCHAR(100) NOT NULL,
    revision      VARCHAR(40)  NOT NULL,
    build_number  VARCHAR(20)  NOT NULL,
    docker_digest VARCHAR(100) NOT NULL,
    labeled_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_label_revision UNIQUE (project, revision)
);
