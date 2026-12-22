-- One-time additive migration for Amna's committee screens.
-- Back up sms_db before running. This keeps existing rows and shared column names.
-- Do not run this on a database that already has these columns/tables.

USE sms_db;

CREATE TABLE program_levels (
    program_level_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE
);

INSERT INTO program_levels (name) VALUES
    ('BS'), ('MS/MPhil'), ('Associate Degree'), ('PhD');

ALTER TABLE scholarships
    MODIFY amount DECIMAL(10,2) NULL,
    ADD COLUMN details TEXT NULL,
    ADD COLUMN eligible_program_level_id INT NULL,
    ADD CONSTRAINT fk_scholarships_program_level
        FOREIGN KEY (eligible_program_level_id) REFERENCES program_levels(program_level_id);

ALTER TABLE advertisements
    ADD COLUMN poster_path VARCHAR(500) NULL,
    ADD COLUMN opens_at DATETIME NULL,
    ADD COLUMN deadline_at DATETIME NULL;

UPDATE advertisements
SET opens_at = TIMESTAMP(start_date, '00:00:00'),
    deadline_at = TIMESTAMP(end_date, '23:59:59')
WHERE opens_at IS NULL OR deadline_at IS NULL;

ALTER TABLE applications
    MODIFY status ENUM('Submitted', 'Under Review', 'Needs Correction', 'Completed')
        NOT NULL DEFAULT 'Submitted';

ALTER TABLE documents
    ADD COLUMN review_status VARCHAR(30) NOT NULL DEFAULT 'Not Reviewed',
    ADD COLUMN reviewed_by INT NULL,
    ADD COLUMN reviewed_at DATETIME NULL,
    ADD CONSTRAINT fk_documents_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES committee_profiles(user_id);

CREATE TABLE interviews (
    interview_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    committee_user_id INT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Scheduled',
    CONSTRAINT fk_interviews_application FOREIGN KEY (application_id)
        REFERENCES applications(application_id),
    CONSTRAINT fk_interviews_committee FOREIGN KEY (committee_user_id)
        REFERENCES committee_profiles(user_id)
);

CREATE TABLE interview_assessments (
    assessment_id INT AUTO_INCREMENT PRIMARY KEY,
    interview_id INT NOT NULL UNIQUE,
    committee_user_id INT NULL,
    attendance VARCHAR(30) NOT NULL,
    notes TEXT NULL,
    assessed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_interview_assessments_interview FOREIGN KEY (interview_id)
        REFERENCES interviews(interview_id),
    CONSTRAINT fk_interview_assessments_committee FOREIGN KEY (committee_user_id)
        REFERENCES committee_profiles(user_id)
);

CREATE TABLE interview_assessment_scores (
    score_id INT AUTO_INCREMENT PRIMARY KEY,
    assessment_id INT NOT NULL,
    criterion_name VARCHAR(60) NOT NULL,
    awarded_score INT NOT NULL,
    maximum_score INT NOT NULL DEFAULT 10,
    CONSTRAINT uq_assessment_criterion UNIQUE (assessment_id, criterion_name),
    CONSTRAINT fk_assessment_scores_assessment FOREIGN KEY (assessment_id)
        REFERENCES interview_assessments(assessment_id)
);
