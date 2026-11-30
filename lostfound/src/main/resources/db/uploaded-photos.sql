CREATE TABLE IF NOT EXISTS uploaded_photos (
    name VARCHAR(48) NOT NULL PRIMARY KEY,
    content_type VARCHAR(24) NOT NULL,
    contents MEDIUMBLOB NOT NULL
);
