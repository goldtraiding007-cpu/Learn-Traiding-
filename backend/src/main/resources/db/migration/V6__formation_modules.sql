CREATE TABLE formation_modules (
    id UUID PRIMARY KEY,

    formation_id UUID NOT NULL,

    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL DEFAULT '',

    position INTEGER NOT NULL,

    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT fk_formation_modules_formation
       FOREIGN KEY (formation_id)
           REFERENCES formations(id),

    CONSTRAINT ck_formation_modules_title
       CHECK (length(trim(title)) > 0),

    CONSTRAINT ck_formation_modules_position
       CHECK (position >= 1),

    CONSTRAINT uq_formation_modules_position
       UNIQUE (formation_id, position)
           DEFERRABLE INITIALLY DEFERRED
);