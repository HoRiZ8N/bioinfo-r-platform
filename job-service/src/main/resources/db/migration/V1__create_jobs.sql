CREATE TABLE experiments
(
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL,
    task_id    VARCHAR(100) NOT NULL,
    title      VARCHAR(255) NOT NULL,
    sweep      JSONB        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_experiments_user ON experiments (user_id, created_at DESC);

CREATE TABLE jobs
(
    id            UUID PRIMARY KEY,
    user_id       UUID         NOT NULL,
    task_id       VARCHAR(100) NOT NULL,
    experiment_id UUID REFERENCES experiments (id) ON DELETE CASCADE,
    params        JSONB        NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    result        JSONB,
    error         TEXT,
    created_at    TIMESTAMPTZ  NOT NULL,
    started_at    TIMESTAMPTZ,
    finished_at   TIMESTAMPTZ,
    duration_ms   BIGINT
);

CREATE INDEX idx_jobs_user_created ON jobs (user_id, created_at DESC);
CREATE INDEX idx_jobs_experiment ON jobs (experiment_id);
