USE sms_db;

-- Applicant-provided explanation is specific to an application submission.
ALTER TABLE applications
    ADD COLUMN applicant_statement TEXT NULL AFTER skills;
