CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(120),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE projects (
    id          BIGSERIAL PRIMARY KEY,
    owner_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(120) NOT NULL,
    slug        VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_project_owner_slug UNIQUE (owner_id, slug)
);

CREATE INDEX idx_projects_owner ON projects(owner_id);

CREATE TABLE environments (
    id          BIGSERIAL PRIMARY KEY,
    project_id  BIGINT       NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name        VARCHAR(120) NOT NULL,
    slug        VARCHAR(120) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_env_project_slug UNIQUE (project_id, slug)
);

CREATE INDEX idx_environments_project ON environments(project_id);

CREATE TABLE api_keys (
    id              BIGSERIAL PRIMARY KEY,
    environment_id  BIGINT       NOT NULL REFERENCES environments(id) ON DELETE CASCADE,
    name            VARCHAR(120) NOT NULL,
    key_hash        VARCHAR(128) NOT NULL UNIQUE,
    key_prefix      VARCHAR(16)  NOT NULL,
    key_last4       VARCHAR(8)   NOT NULL,
    revoked_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_used_at    TIMESTAMPTZ
);

CREATE INDEX idx_api_keys_environment ON api_keys(environment_id);

CREATE TABLE feature_flags (
    id              BIGSERIAL PRIMARY KEY,
    environment_id  BIGINT       NOT NULL REFERENCES environments(id) ON DELETE CASCADE,
    flag_key        VARCHAR(120) NOT NULL,
    description     VARCHAR(500),
    default_enabled BOOLEAN      NOT NULL DEFAULT FALSE,
    rules_json      JSONB        NOT NULL DEFAULT '[]'::jsonb,
    archived        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_flag_env_key UNIQUE (environment_id, flag_key)
);

CREATE INDEX idx_flags_environment ON feature_flags(environment_id);
