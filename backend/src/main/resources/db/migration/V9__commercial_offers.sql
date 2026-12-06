CREATE TABLE commercial_offers (
                                   id UUID PRIMARY KEY,

                                   name VARCHAR(200) NOT NULL,
                                   description TEXT NOT NULL DEFAULT '',

                                   price NUMERIC(12, 2) NOT NULL,
                                   currency VARCHAR(3) NOT NULL DEFAULT 'MAD',

                                   coaching_included BOOLEAN NOT NULL DEFAULT FALSE,
                                   coaching_sessions INTEGER NOT NULL DEFAULT 0,
                                   coaching_description TEXT NOT NULL DEFAULT '',

                                   created_at TIMESTAMPTZ NOT NULL,
                                   updated_at TIMESTAMPTZ NOT NULL,

                                   CONSTRAINT ck_commercial_offers_name
                                       CHECK (length(trim(name)) > 0),

                                   CONSTRAINT ck_commercial_offers_price
                                       CHECK (price >= 0),

                                   CONSTRAINT ck_commercial_offers_currency
                                       CHECK (currency = 'MAD'),

                                   CONSTRAINT ck_commercial_offers_coaching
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

CREATE TABLE commercial_offer_formations (
                                             id UUID PRIMARY KEY,

                                             offer_id UUID NOT NULL,
                                             formation_id UUID NOT NULL,
                                             access_duration_months INTEGER NOT NULL,

                                             CONSTRAINT fk_commercial_offer_formations_offer
                                                 FOREIGN KEY (offer_id)
                                                     REFERENCES commercial_offers(id),

                                             CONSTRAINT fk_commercial_offer_formations_formation
                                                 FOREIGN KEY (formation_id)
                                                     REFERENCES formations(id),

                                             CONSTRAINT uq_commercial_offer_formations_pair
                                                 UNIQUE (offer_id, formation_id),

                                             CONSTRAINT ck_commercial_offer_formations_duration
                                                 CHECK (access_duration_months BETWEEN 1 AND 120)
);

CREATE INDEX ix_commercial_offer_formations_formation
    ON commercial_offer_formations(formation_id);