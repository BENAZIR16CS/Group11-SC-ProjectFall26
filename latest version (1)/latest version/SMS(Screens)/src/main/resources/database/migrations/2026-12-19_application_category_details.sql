USE sms_db;

-- Run once on databases created before this change.
ALTER TABLE applications
    ADD COLUMN total_family_members TINYINT UNSIGNED NULL AFTER sibling_count,
    ADD COLUMN awards TEXT NULL AFTER is_orphan,
    ADD COLUMN skills TEXT NULL AFTER awards,
    ADD CONSTRAINT chk_applications_family_members
        CHECK (total_family_members IS NULL OR total_family_members BETWEEN 1 AND 30);
