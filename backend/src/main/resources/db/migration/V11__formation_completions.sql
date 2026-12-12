CREATE TABLE formation_completions (
                                       id UUID PRIMARY KEY,

                                       user_id UUID NOT NULL,
                                       formation_id UUID NOT NULL,

                                       completed_at TIMESTAMPTZ NOT NULL,

                                       CONSTRAINT fk_formation_completions_user
                                           FOREIGN KEY (user_id)
                                               REFERENCES users(id),

                                       CONSTRAINT fk_formation_completions_formation
                                           FOREIGN KEY (formation_id)
                                               REFERENCES formations(id),

                                       CONSTRAINT uq_formation_completions_user_formation
                                           UNIQUE (user_id, formation_id)
);

CREATE INDEX ix_formation_completions_formation
    ON formation_completions(formation_id);