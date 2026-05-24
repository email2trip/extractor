ALTER TABLE trip_segment
    ADD COLUMN origin_city VARCHAR(120),
    ADD COLUMN origin_country_code VARCHAR(8),
    ADD COLUMN origin_country_name VARCHAR(120),
    ADD COLUMN destination_city VARCHAR(120),
    ADD COLUMN destination_country_code VARCHAR(8),
    ADD COLUMN destination_country_name VARCHAR(120);
