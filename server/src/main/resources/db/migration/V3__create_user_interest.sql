CREATE TABLE user_interest (
    user_id BIGINT NOT NULL,
    interest VARCHAR(32) NOT NULL,
    CONSTRAINT pk_user_interest PRIMARY KEY (user_id, interest),
    CONSTRAINT fk_user_interest_user_account FOREIGN KEY (user_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT ck_user_interest_interest CHECK (interest IN (
        'CULTURE_HISTORIC',
        'NATURE',
        'SHOPPING',
        'NIGHTLIFE',
        'RELIGIOUS'
    ))
);

INSERT INTO user_interest (user_id, interest)
SELECT id, 'CULTURE_HISTORIC'
FROM user_account
WHERE email = 'demo@email2trip.xyz'
ON CONFLICT (user_id, interest) DO NOTHING;

INSERT INTO user_interest (user_id, interest)
SELECT id, 'NATURE'
FROM user_account
WHERE email = 'demo@email2trip.xyz'
ON CONFLICT (user_id, interest) DO NOTHING;

INSERT INTO user_interest (user_id, interest)
SELECT id, 'SHOPPING'
FROM user_account
WHERE email = 'guest@email2trip.xyz'
ON CONFLICT (user_id, interest) DO NOTHING;

INSERT INTO user_interest (user_id, interest)
SELECT id, 'NIGHTLIFE'
FROM user_account
WHERE email = 'guest@email2trip.xyz'
ON CONFLICT (user_id, interest) DO NOTHING;
