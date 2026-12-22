ALTER TABLE enforcement_zone
    ADD COLUMN file_source VARCHAR(255);

ALTER TABLE enforcement_zone
    ADD COLUMN file_location VARCHAR(255)