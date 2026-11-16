CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    password_hash TEXT,
    role VARCHAR(30) NOT NULL
       CHECK (role IN ('ADMIN', 'CONTENT_MANAGER', 'USER')),
    status VARCHAR(20) NOT NULL DEFAULT 'INVITED'
       CHECK (status IN ('INVITED', 'ACTIVE', 'DISABLED')),
    first_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX ux_users_email ON users (lower(email));