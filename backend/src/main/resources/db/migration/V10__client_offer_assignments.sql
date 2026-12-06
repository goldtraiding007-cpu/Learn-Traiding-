CREATE TABLE client_offer_assignments (
                                          id UUID PRIMARY KEY,

                                          client_id UUID NOT NULL,
                                          source_offer_id UUID NOT NULL,

                                          offer_name VARCHAR(200) NOT NULL,
                                          offer_description TEXT NOT NULL DEFAULT '',

                                          price NUMERIC(12, 2) NOT NULL,
                                          currency VARCHAR(3) NOT NULL,

                                          coaching_included BOOLEAN NOT NULL,
                                          coaching_sessions INTEGER NOT NULL,
                                          coaching_description TEXT NOT NULL DEFAULT '',

                                          assigned_by UUID NOT NULL,
                                          assigned_at TIMESTAMPTZ NOT NULL,
                                          activated_at TIMESTAMPTZ,

                                          CONSTRAINT fk_client_offer_assignments_client
                                              FOREIGN KEY (client_id)
                                                  REFERENCES users(id),

                                          CONSTRAINT fk_client_offer_assignments_offer
                                              FOREIGN KEY (source_offer_id)
                                                  REFERENCES commercial_offers(id),

                                          CONSTRAINT fk_client_offer_assignments_admin
                                              FOREIGN KEY (assigned_by)
                                                  REFERENCES users(id),

                                          CONSTRAINT ck_client_offer_assignments_price
                                              CHECK (price >= 0),

                                          CONSTRAINT ck_client_offer_assignments_currency
                                              CHECK (currency = 'MAD'),

                                          CONSTRAINT ck_client_offer_assignments_activation
                                              CHECK (
                                                  activated_at IS NULL
                                                      OR activated_at >= assigned_at
                                                  ),

                                          CONSTRAINT ck_client_offer_assignments_coaching
                                              CHECK (
                                                  (
                                                      coaching_included = FALSE
                                                          AND coaching_sessions = 0
                                                          AND coaching_description = ''
                                                      )
                                                      OR
                                                  (
                                                      coaching_included = TRUE
                                                          AND coaching_sessions BETWEEN 1 AND 1000
                                                          AND length(trim(coaching_description)) > 0
                                                      )
                                                  )
);

CREATE INDEX ix_client_offer_assignments_client
    ON client_offer_assignments(client_id);

CREATE INDEX ix_client_offer_assignments_client_offer
    ON client_offer_assignments(client_id, source_offer_id);

CREATE TABLE client_offer_assignment_formations (
                                                    id UUID PRIMARY KEY,

                                                    assignment_id UUID NOT NULL,
                                                    formation_id UUID NOT NULL,

                                                    formation_title VARCHAR(200) NOT NULL,
                                                    access_duration_months INTEGER NOT NULL,

                                                    starts_at TIMESTAMPTZ,
                                                    expires_at TIMESTAMPTZ,

                                                    CONSTRAINT fk_client_offer_assignment_formations_assignment
                                                        FOREIGN KEY (assignment_id)
                                                            REFERENCES client_offer_assignments(id),

                                                    CONSTRAINT fk_client_offer_assignment_formations_formation
                                                        FOREIGN KEY (formation_id)
                                                            REFERENCES formations(id),

                                                    CONSTRAINT uq_client_offer_assignment_formations
                                                        UNIQUE (assignment_id, formation_id),

                                                    CONSTRAINT ck_client_offer_assignment_formations_duration
                                                        CHECK (access_duration_months BETWEEN 1 AND 120),

                                                    CONSTRAINT ck_client_offer_assignment_formations_dates
                                                        CHECK (
                                                            (
                                                                starts_at IS NULL
                                                                    AND expires_at IS NULL
                                                                )
                                                                OR
                                                            (
                                                                starts_at IS NOT NULL
                                                                    AND expires_at IS NOT NULL
                                                                    AND expires_at > starts_at
                                                                )
                                                            )
);

CREATE INDEX ix_client_offer_assignment_formations_formation
    ON client_offer_assignment_formations(formation_id);