CREATE TABLE formations (
    id UUID PRIMARY KEY,

    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    created_by UUID NOT NULL REFERENCES users(id),

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    archived_at TIMESTAMPTZ,

    CONSTRAINT ck_formations_status
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),

    CONSTRAINT ck_formations_title
        CHECK (length(trim(title)) > 0)
);

CREATE INDEX ix_formations_created_by
    ON formations(created_by);

CREATE INDEX ix_formations_status
    ON formations(status);

CREATE TABLE content_assignments (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL REFERENCES users(id),
    formation_id UUID NOT NULL REFERENCES formations(id),

    assigned_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT ux_content_assignments_user_formation
     UNIQUE (user_id, formation_id)
);

CREATE INDEX ix_content_assignments_formation
    ON content_assignments(formation_id);