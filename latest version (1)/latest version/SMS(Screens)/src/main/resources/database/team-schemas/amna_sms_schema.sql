-- DEPRECATED: this was Amna's separate, older schema and does not match sms_db.
-- Do not import it. For an existing shared sms_db use ../migrations/2026-12-15_amna_workflow_sms_db.sql.
-- Scholarship Management System database schema for MariaDB / XAMPP.
-- This script is safe to re-run: it creates missing objects and does not delete data.
-- Select the target database in phpMyAdmin before importing. The team's default name is sms_db.

-- Academic departments own one or more programs.
CREATE TABLE IF NOT EXISTS departments (
    department_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- Degree levels are separate from named academic programs and match the advertisement form.
CREATE TABLE IF NOT EXISTS program_levels (
    program_level_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS programs (
    program_id INT AUTO_INCREMENT PRIMARY KEY,
    department_id INT NOT NULL,
    program_level_id INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    CONSTRAINT fk_program_department FOREIGN KEY (department_id)
        REFERENCES departments(department_id),
    CONSTRAINT fk_program_level FOREIGN KEY (program_level_id)
        REFERENCES program_levels(program_level_id),
    CONSTRAINT uq_program_department_name UNIQUE (department_id, name)
) ENGINE=InnoDB;

INSERT IGNORE INTO program_levels (name)
VALUES ('BS'), ('MS/MPhil'), ('Associate Degree'), ('PhD');

-- Login secrets are stored as a salted hash, never as a plain-text password.
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    password_salt VARCHAR(255) NOT NULL,
    user_type VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_user_type CHECK (user_type IN ('STUDENT', 'COMMITTEE'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_profiles (
    registration_number VARCHAR(20) PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    program_id INT NOT NULL,
    section VARCHAR(20),
    CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_student_program FOREIGN KEY (program_id) REFERENCES programs(program_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS committee_profiles (
    committee_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    phone_number VARCHAR(30),
    CONSTRAINT fk_committee_user FOREIGN KEY (user_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

-- A scholarship is the reusable opportunity; an advertisement is its dated posting.
CREATE TABLE IF NOT EXISTS scholarships (
    scholarship_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    scholarship_type VARCHAR(30) NOT NULL,
    eligible_program_level_id INT NOT NULL,
    details TEXT NOT NULL,
    amount DECIMAL(12,2),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_scholarship_program_level FOREIGN KEY (eligible_program_level_id)
        REFERENCES program_levels(program_level_id),
    CONSTRAINT uq_scholarship_level UNIQUE (name, scholarship_type, eligible_program_level_id),
    CONSTRAINT chk_scholarship_amount CHECK (amount IS NULL OR amount >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS advertisements (
    advertisement_id INT AUTO_INCREMENT PRIMARY KEY,
    scholarship_id INT NOT NULL,
    committee_id INT,
    poster_path VARCHAR(500) NOT NULL,
    opens_at DATETIME NOT NULL,
    deadline_at DATETIME NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_advertisement_scholarship FOREIGN KEY (scholarship_id)
        REFERENCES scholarships(scholarship_id),
    CONSTRAINT fk_advertisement_committee FOREIGN KEY (committee_id)
        REFERENCES committee_profiles(committee_id),
    CONSTRAINT chk_advertisement_dates CHECK (deadline_at > opens_at),
    INDEX idx_advertisement_deadline (deadline_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS applications (
    application_id INT AUTO_INCREMENT PRIMARY KEY,
    application_number VARCHAR(30) NOT NULL UNIQUE,
    registration_number VARCHAR(20) NOT NULL,
    scholarship_id INT NOT NULL,
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(30) NOT NULL DEFAULT 'Submitted',
    cgpa DECIMAL(3,2),
    family_income DECIMAL(10,2),
    monthly_bills DECIMAL(10,2),
    sibling_count VARCHAR(12),
    is_orphan BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_application_student FOREIGN KEY (registration_number)
        REFERENCES student_profiles(registration_number),
    CONSTRAINT fk_application_scholarship FOREIGN KEY (scholarship_id)
        REFERENCES scholarships(scholarship_id),
    CONSTRAINT uq_student_scholarship_application UNIQUE (registration_number, scholarship_id),
    CONSTRAINT chk_application_status CHECK
        (status IN ('Submitted', 'Under Review', 'Needs Correction', 'Completed')),
    CONSTRAINT chk_application_cgpa CHECK (cgpa IS NULL OR (cgpa >= 0 AND cgpa <= 4.00)),
    CONSTRAINT chk_application_family_income CHECK (family_income IS NULL OR family_income >= 0),
    CONSTRAINT chk_application_monthly_bills CHECK (monthly_bills IS NULL OR monthly_bills >= 0),
    CONSTRAINT chk_application_sibling_count CHECK
        (sibling_count IS NULL OR sibling_count IN ('0', '1', '2', '3', '4 or more')),
    INDEX idx_application_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    document_type VARCHAR(60) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_status VARCHAR(30) NOT NULL DEFAULT 'Not Reviewed',
    reviewed_by INT,
    reviewed_at DATETIME,
    CONSTRAINT fk_document_application FOREIGN KEY (application_id)
        REFERENCES applications(application_id),
    CONSTRAINT fk_document_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES committee_profiles(committee_id),
    CONSTRAINT chk_document_review_status CHECK
        (review_status IN ('Not Reviewed', 'Verified', 'Needs Correction')),
    CONSTRAINT uq_application_document_type UNIQUE (application_id, document_type),
    INDEX idx_document_application (application_id)
) ENGINE=InnoDB;

-- One current interview record per application; changing a schedule updates its slot.
CREATE TABLE IF NOT EXISTS interviews (
    interview_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    committee_id INT,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    meeting_link VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'Scheduled',
    CONSTRAINT fk_interview_application FOREIGN KEY (application_id)
        REFERENCES applications(application_id),
    CONSTRAINT fk_interview_committee FOREIGN KEY (committee_id)
        REFERENCES committee_profiles(committee_id),
    CONSTRAINT chk_interview_times CHECK (ends_at > starts_at),
    CONSTRAINT chk_interview_status CHECK
        (status IN ('Scheduled', 'In Progress', 'Interview Taken', 'Absent / Not Joined')),
    INDEX idx_interview_starts_at (starts_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS interview_assessments (
    assessment_id INT AUTO_INCREMENT PRIMARY KEY,
    interview_id INT NOT NULL UNIQUE,
    committee_id INT,
    attendance VARCHAR(25) NOT NULL,
    notes TEXT,
    assessed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_interview FOREIGN KEY (interview_id)
        REFERENCES interviews(interview_id),
    CONSTRAINT fk_assessment_committee FOREIGN KEY (committee_id)
        REFERENCES committee_profiles(committee_id),
    CONSTRAINT chk_assessment_attendance CHECK
        (attendance IN ('Attended', 'Absent / Not Joined'))
) ENGINE=InnoDB;

-- One row per scored criterion. The average is calculated from these rows when needed.
CREATE TABLE IF NOT EXISTS interview_assessment_scores (
    score_id INT AUTO_INCREMENT PRIMARY KEY,
    assessment_id INT NOT NULL,
    criterion_name VARCHAR(50) NOT NULL,
    awarded_score TINYINT UNSIGNED NOT NULL,
    maximum_score TINYINT UNSIGNED NOT NULL DEFAULT 10,
    CONSTRAINT fk_score_assessment FOREIGN KEY (assessment_id)
        REFERENCES interview_assessments(assessment_id) ON DELETE CASCADE,
    CONSTRAINT uq_assessment_criterion UNIQUE (assessment_id, criterion_name),
    CONSTRAINT chk_score_range CHECK
        (maximum_score = 10 AND awarded_score <= maximum_score)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS feedback (
    feedback_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    committee_id INT,
    feedback_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision VARCHAR(30) NOT NULL,
    reason TEXT,
    CONSTRAINT fk_feedback_application FOREIGN KEY (application_id)
        REFERENCES applications(application_id),
    CONSTRAINT fk_feedback_committee FOREIGN KEY (committee_id)
        REFERENCES committee_profiles(committee_id),
    INDEX idx_feedback_application (application_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS scholarship_awards (
    award_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    award_date DATE NOT NULL,
    CONSTRAINT fk_award_application FOREIGN KEY (application_id)
        REFERENCES applications(application_id)
) ENGINE=InnoDB;
