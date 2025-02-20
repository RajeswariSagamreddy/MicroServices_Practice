CREATE TABLE IF NOT EXISTS song (
    id INTEGER PRIMARY KEY NOT NULL,
    name VARCHAR(100) NOT NULL,
    artist VARCHAR(100) NOT NULL,
    album VARCHAR(100) NOT NULL,
    duration VARCHAR(5) NOT NULL,
    year VARCHAR(4) NOT NULL,
    CONSTRAINT chk_duration_format CHECK (duration ~ '^[0-9]{2}:[0-5][0-9]$'),
    CONSTRAINT chk_year_format CHECK (year >= '1900' AND year <= '2999')
);