CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(30)  NOT NULL CHECK (role IN ('ADMIN', 'GESTIONNAIRE')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE
);