-- DEPRECATED: this migration targets Amna's old separate schema and uses old column names.
-- Do not run it against the shared sms_db. Use ../migrations/2026-12-15_amna_workflow_sms_db.sql instead.
-- One-time migration for an existing sms_db created from the previous project schema.
-- Back up the database in phpMyAdmin before running this file.
-- This migration assumes the previous schema still has:
--   student_profiles.cgpa, orphan_status, household_income
--   applications.reviewer_notes
-- Do not import this file into a brand-new database; import database/sms_schema.sql there.

-- Application financial/academic details are snapshots of what was submitted for this scholarship.
ALTER TABLE applications
    ADD COLUMN cgpa DECIMAL(3,2) NULL,
    ADD COLUMN family_income DECIMAL(10,2) NULL,
    ADD COLUMN monthly_bills DECIMAL(10,2) NULL,
    ADD COLUMN sibling_count VARCHAR(12) NULL,
    ADD COLUMN is_orphan BOOLEAN NOT NULL DEFAULT FALSE;

-- Preserve values that the old schema kept on the student's reusable profile.
UPDATE applications a
JOIN student_profiles sp ON sp.registration_number = a.registration_number
SET a.cgpa = COALESCE(a.cgpa, sp.cgpa),
    a.family_income = COALESCE(a.family_income, sp.household_income),
    a.is_orphan = sp.orphan_status;

-- Move the old free-text review note into the review-history table before removing it.
INSERT INTO feedback (application_id, committee_id, feedback_date, decision, reason)
SELECT a.application_id, NULL, COALESCE(a.submitted_at, CURRENT_TIMESTAMP),
       CASE WHEN a.status = 'Needs Correction' THEN 'Needs Correction' ELSE 'Verified' END,
       a.reviewer_notes
FROM applications a
WHERE a.reviewer_notes IS NOT NULL
  AND TRIM(a.reviewer_notes) <> ''
  AND NOT EXISTS (
      SELECT 1 FROM feedback f
      WHERE f.application_id = a.application_id
        AND f.reason = a.reviewer_notes
  );

-- Keep application lifecycle state here; interview states belong only in interviews.status.
UPDATE applications
SET status = CASE
    WHEN status = 'Pending' THEN 'Submitted'
    WHEN status IN ('Verified', 'Scheduled', 'In Progress', 'Interview Taken', 'Absent / Not Joined') THEN 'Completed'
    ELSE status
END;

ALTER TABLE applications
    ADD CONSTRAINT chk_application_status CHECK
        (status IN ('Submitted', 'Under Review', 'Needs Correction', 'Completed')),
    ADD CONSTRAINT chk_application_cgpa CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 4.00)),
    ADD CONSTRAINT chk_application_family_income CHECK (family_income IS NULL OR family_income >= 0),
    ADD CONSTRAINT chk_application_monthly_bills CHECK (monthly_bills IS NULL OR monthly_bills >= 0),
    ADD CONSTRAINT chk_application_sibling_count CHECK
        (sibling_count IS NULL OR sibling_count IN ('0', '1', '2', '3', '4 or more'));

-- Remove duplicated profile-level copies only after the values have been copied above.
ALTER TABLE student_profiles
    DROP CONSTRAINT chk_student_cgpa,
    DROP CONSTRAINT chk_student_income,
    DROP COLUMN cgpa,
    DROP COLUMN household_income,
    DROP COLUMN orphan_status;

ALTER TABLE applications DROP COLUMN reviewer_notes;
