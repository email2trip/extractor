ALTER TABLE trip
    ADD COLUMN trip_type VARCHAR(16) NOT NULL;

ALTER TABLE trip_segment
    ADD COLUMN origin_station VARCHAR(255),
    ADD COLUMN origin_latitude DOUBLE PRECISION,
    ADD COLUMN origin_longitude DOUBLE PRECISION,
    ADD COLUMN destination_station VARCHAR(255),
    ADD COLUMN destination_latitude DOUBLE PRECISION,
    ADD COLUMN destination_longitude DOUBLE PRECISION;
