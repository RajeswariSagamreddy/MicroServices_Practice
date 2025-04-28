CREATE TABLE IF NOT EXISTS resource (
    id SERIAL PRIMARY KEY,
    filename VARCHAR(50),
    filepath VARCHAR(255),
    filestate VARCHAR(50)
);