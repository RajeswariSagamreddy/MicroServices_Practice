CREATE TABLE IF NOT EXISTS storage (
    id SERIAL PRIMARY KEY,
    storagetype VARCHAR(100) NOT NULL,
    bucket VARCHAR(100) NOT NULL,
    path VARCHAR(1000) NOT NULL,
    CONSTRAINT check_storagetype CHECK (storagetype IN ('STAGING', 'PERMANENT'))
);