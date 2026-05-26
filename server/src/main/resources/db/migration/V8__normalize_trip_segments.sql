DELETE FROM trip;

ALTER TABLE trip
    RENAME COLUMN pnr TO booking_reference;

ALTER TABLE trip
    ALTER COLUMN booking_reference TYPE VARCHAR(64),
    ALTER COLUMN start_date TYPE DATE USING NULLIF(start_date, '')::DATE,
    ALTER COLUMN end_date TYPE DATE USING NULLIF(end_date, '')::DATE,
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_trip_trip_type CHECK (trip_type IN ('FLIGHT', 'TRAIN'));

ALTER TABLE trip_segment
    RENAME COLUMN flight_number TO service_number;

ALTER TABLE trip_segment
    ALTER COLUMN departure_date TYPE DATE USING NULLIF(departure_date, '')::DATE,
    ALTER COLUMN departure_time TYPE TIME WITHOUT TIME ZONE USING NULLIF(departure_time, '')::TIME,
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_trip_segment_position CHECK (position >= 0);

CREATE TABLE trip_flight_segment_details (
    segment_id BIGINT PRIMARY KEY,
    departure_airport_code VARCHAR(16),
    departure_airport_name VARCHAR(255),
    departure_city VARCHAR(120),
    departure_country_code VARCHAR(8),
    departure_country_name VARCHAR(120),
    departure_latitude DOUBLE PRECISION,
    departure_longitude DOUBLE PRECISION,
    departure_home_link VARCHAR(1024),
    departure_wikipedia_link VARCHAR(1024),
    arrival_airport_code VARCHAR(16),
    arrival_airport_name VARCHAR(255),
    arrival_city VARCHAR(120),
    arrival_country_code VARCHAR(8),
    arrival_country_name VARCHAR(120),
    arrival_latitude DOUBLE PRECISION,
    arrival_longitude DOUBLE PRECISION,
    arrival_home_link VARCHAR(1024),
    arrival_wikipedia_link VARCHAR(1024),
    airline_code VARCHAR(16),
    airline_name VARCHAR(255),
    airline_alias VARCHAR(255),
    airline_country VARCHAR(120),
    airline_country_code VARCHAR(8),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT fk_trip_flight_segment_details_segment
        FOREIGN KEY (segment_id) REFERENCES trip_segment (id) ON DELETE CASCADE,
    CONSTRAINT ck_trip_flight_departure_latitude CHECK (departure_latitude IS NULL OR departure_latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_trip_flight_departure_longitude CHECK (departure_longitude IS NULL OR departure_longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_trip_flight_arrival_latitude CHECK (arrival_latitude IS NULL OR arrival_latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_trip_flight_arrival_longitude CHECK (arrival_longitude IS NULL OR arrival_longitude BETWEEN -180 AND 180)
);

CREATE TABLE trip_train_segment_details (
    segment_id BIGINT PRIMARY KEY,
    origin_station VARCHAR(255),
    origin_latitude DOUBLE PRECISION,
    origin_longitude DOUBLE PRECISION,
    origin_city VARCHAR(120),
    origin_country_code VARCHAR(8),
    origin_country_name VARCHAR(120),
    destination_station VARCHAR(255),
    destination_latitude DOUBLE PRECISION,
    destination_longitude DOUBLE PRECISION,
    destination_city VARCHAR(120),
    destination_country_code VARCHAR(8),
    destination_country_name VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    CONSTRAINT fk_trip_train_segment_details_segment
        FOREIGN KEY (segment_id) REFERENCES trip_segment (id) ON DELETE CASCADE,
    CONSTRAINT ck_trip_train_origin_latitude CHECK (origin_latitude IS NULL OR origin_latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_trip_train_origin_longitude CHECK (origin_longitude IS NULL OR origin_longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_trip_train_destination_latitude CHECK (destination_latitude IS NULL OR destination_latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_trip_train_destination_longitude CHECK (destination_longitude IS NULL OR destination_longitude BETWEEN -180 AND 180)
);

ALTER TABLE trip_segment
    DROP COLUMN departure_airport_code,
    DROP COLUMN departure_airport_name,
    DROP COLUMN departure_city,
    DROP COLUMN departure_country_code,
    DROP COLUMN departure_country_name,
    DROP COLUMN departure_latitude,
    DROP COLUMN departure_longitude,
    DROP COLUMN departure_home_link,
    DROP COLUMN departure_wikipedia_link,
    DROP COLUMN arrival_airport_code,
    DROP COLUMN arrival_airport_name,
    DROP COLUMN arrival_city,
    DROP COLUMN arrival_country_code,
    DROP COLUMN arrival_country_name,
    DROP COLUMN arrival_latitude,
    DROP COLUMN arrival_longitude,
    DROP COLUMN arrival_home_link,
    DROP COLUMN arrival_wikipedia_link,
    DROP COLUMN airline_code,
    DROP COLUMN airline_name,
    DROP COLUMN airline_alias,
    DROP COLUMN airline_country,
    DROP COLUMN airline_country_code,
    DROP COLUMN origin_station,
    DROP COLUMN origin_latitude,
    DROP COLUMN origin_longitude,
    DROP COLUMN origin_city,
    DROP COLUMN origin_country_code,
    DROP COLUMN origin_country_name,
    DROP COLUMN destination_station,
    DROP COLUMN destination_latitude,
    DROP COLUMN destination_longitude,
    DROP COLUMN destination_city,
    DROP COLUMN destination_country_code,
    DROP COLUMN destination_country_name;

ALTER TABLE trip_saved_recommendation
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_trip_saved_recommendation_days CHECK (days >= 1);

ALTER TABLE trip_saved_recommendation_day
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_trip_saved_recommendation_day_position CHECK (position >= 0),
    ADD CONSTRAINT ck_trip_saved_recommendation_day_day_number CHECK (day_number >= 1);

ALTER TABLE trip_saved_recommendation_place
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_trip_saved_recommendation_place_position CHECK (position >= 0),
    ADD CONSTRAINT ck_trip_saved_recommendation_place_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    ADD CONSTRAINT ck_trip_saved_recommendation_place_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);

ALTER TABLE user_account
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now();

CREATE INDEX ix_trip_user_id_id ON trip (user_id, id DESC);
CREATE INDEX ix_trip_user_id_start_date ON trip (user_id, start_date DESC);
CREATE INDEX ix_trip_segment_trip_id ON trip_segment (trip_id);
CREATE INDEX ix_trip_saved_recommendation_trip_id ON trip_saved_recommendation (trip_id);
CREATE INDEX ix_trip_saved_recommendation_day_recommendation_id ON trip_saved_recommendation_day (recommendation_id);
CREATE INDEX ix_trip_saved_recommendation_place_day_id ON trip_saved_recommendation_place (recommendation_day_id);

CREATE FUNCTION set_updated_at()
RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tr_user_account_updated_at
    BEFORE UPDATE ON user_account
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_updated_at
    BEFORE UPDATE ON trip
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_segment_updated_at
    BEFORE UPDATE ON trip_segment
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_flight_segment_details_updated_at
    BEFORE UPDATE ON trip_flight_segment_details
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_train_segment_details_updated_at
    BEFORE UPDATE ON trip_train_segment_details
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_saved_recommendation_updated_at
    BEFORE UPDATE ON trip_saved_recommendation
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_saved_recommendation_day_updated_at
    BEFORE UPDATE ON trip_saved_recommendation_day
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER tr_trip_saved_recommendation_place_updated_at
    BEFORE UPDATE ON trip_saved_recommendation_place
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
