CREATE TABLE account_invitations (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL
    REFERENCES users(id),

    token_hash VARCHAR(64) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,

    CONSTRAINT ux_account_invitations_token_hash
    UNIQUE (token_hash),

    CONSTRAINT ck_account_invitations_expiration
    CHECK (expires_at > created_at),

    CONSTRAINT ck_account_invitations_used_at
    CHECK (used_at IS NULL OR used_at >= created_at)
);

CREATE INDEX ix_account_invitations_user_id
    ON account_invitations(user_id);