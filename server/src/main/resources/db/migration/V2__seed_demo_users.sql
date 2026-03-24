INSERT INTO user_account (email, password_hash)
VALUES
    ('demo@email2trip.xyz', '$2a$10$WaprQcuGXRTMmiq24sMnO.h6QaBGHGVwxA0QxujoRFoUI6ZoCZuPu'),
    ('guest@email2trip.xyz', '$2a$10$7qhVfnO0r/EhnGsvoGFtYub0g1WymCiaCR2rKkHYBoWXEQ2asQVxG')
ON CONFLICT (email) DO NOTHING;
