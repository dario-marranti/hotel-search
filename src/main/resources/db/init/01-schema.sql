CREATE TABLE IF NOT EXISTS hotel_search (
    id        BIGSERIAL    PRIMARY KEY,
    search_id VARCHAR(36)  NOT NULL,
    hotel_id  VARCHAR(50)  NOT NULL,
    check_in  DATE         NOT NULL,
    check_out DATE         NOT NULL,
    ages      INTEGER[]    NOT NULL,
    CONSTRAINT uq_hotel_search_search_id UNIQUE (search_id)
);

-- Lookup by searchId (unique index also backs the constraint above)
CREATE INDEX IF NOT EXISTS idx_hs_search_id
    ON hotel_search (search_id);

-- Supports count-by-identical-criteria queries
CREATE INDEX IF NOT EXISTS idx_hs_criteria
    ON hotel_search (hotel_id, check_in, check_out);
