ALTER TABLE users
    ADD COLUMN credentials_version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE password_reset_tokens (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL REFERENCES users(id),

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,

    CONSTRAINT ck_password_reset_expiration
       CHECK (expires_at > created_at)
);

CREATE INDEX ix_password_reset_tokens_user
    ON password_reset_tokens(user_id);