-- Store the meeting URL with the scheduled interview, linked to its application.
USE sms_db;

ALTER TABLE interviews
    ADD COLUMN meeting_link VARCHAR(500) NULL AFTER ends_at;
