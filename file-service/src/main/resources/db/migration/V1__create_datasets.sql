CREATE TABLE datasets
(
    id             UUID PRIMARY KEY,
    owner_id       UUID,
    name           VARCHAR(255) NOT NULL,
    kind           VARCHAR(20)  NOT NULL,
    size_bytes     BIGINT       NOT NULL,
    sha256         VARCHAR(64)  NOT NULL,
    object_key     VARCHAR(512) NOT NULL,
    sequence_count INTEGER,
    created_at     TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_datasets_owner ON datasets (owner_id);
CREATE UNIQUE INDEX uq_datasets_system_name ON datasets (name) WHERE owner_id IS NULL;

CREATE SEQUENCE fasta_sequences_seq INCREMENT BY 500;

CREATE TABLE fasta_sequences
(
    id          BIGINT PRIMARY KEY,
    dataset_id  UUID          NOT NULL REFERENCES datasets (id) ON DELETE CASCADE,
    seq_id      VARCHAR(255)  NOT NULL,
    description VARCHAR(500)  NOT NULL,
    length      BIGINT        NOT NULL
);

CREATE INDEX idx_fasta_sequences_dataset_seq ON fasta_sequences (dataset_id, seq_id);
