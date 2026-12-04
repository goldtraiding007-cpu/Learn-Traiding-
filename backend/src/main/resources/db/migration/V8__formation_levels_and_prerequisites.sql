ALTER TABLE formations
    ADD COLUMN level VARCHAR(10) NOT NULL DEFAULT 'N1';

ALTER TABLE formations
    ADD CONSTRAINT ck_formations_level
        CHECK (level IN ('N1', 'N2', 'N3'));

CREATE TABLE formation_prerequisites (
     id UUID PRIMARY KEY,

     formation_id UUID NOT NULL,
     prerequisite_formation_id UUID NOT NULL,

     CONSTRAINT fk_formation_prerequisites_formation
         FOREIGN KEY (formation_id)
             REFERENCES formations(id),

     CONSTRAINT fk_formation_prerequisites_prerequisite
         FOREIGN KEY (prerequisite_formation_id)
             REFERENCES formations(id),

     CONSTRAINT uq_formation_prerequisites_pair
         UNIQUE (formation_id, prerequisite_formation_id),

     CONSTRAINT ck_formation_prerequisites_not_self
         CHECK (formation_id <> prerequisite_formation_id)
);

CREATE INDEX ix_formation_prerequisites_reverse
    ON formation_prerequisites(prerequisite_formation_id);