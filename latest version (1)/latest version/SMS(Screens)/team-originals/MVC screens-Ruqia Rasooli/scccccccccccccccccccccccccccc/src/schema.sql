-- ============================================================================
-- Scholarship Database Schema — Version 2.0 (Normalized 3NF for XAMPP / MySQL)
-- Import this file into XAMPP phpMyAdmin (http://localhost/phpmyadmin)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS scholarship_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE scholarship_db;

-- Drop in reverse dependency order for clean re-import
DROP TABLE IF EXISTS advertisements;
DROP TABLE IF EXISTS scholarship_awards;
DROP TABLE IF EXISTS feedback;
DROP TABLE IF EXISTS documents;
DROP TABLE IF EXISTS applications;
DROP TABLE IF EXISTS scholarships;
DROP TABLE IF EXISTS committee_profiles;
DROP TABLE IF EXISTS student_profiles;
DROP TABLE IF EXISTS programs;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS users;

-- 1. users: Account table used by Registration and Login
CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    role          VARCHAR(30)  NOT NULL,
    password_salt VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    CONSTRAINT chk_users_role CHECK (role IN ('Student', 'Committee Member'))
) ENGINE=InnoDB;

-- 2. departments: Stores each academic department once
CREATE TABLE departments (
    dept_id INT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- 3. programs: Links each degree program to its department
CREATE TABLE programs (
    program_id INT AUTO_INCREMENT PRIMARY KEY,
    dept_id    INT NOT NULL,
    name       VARCHAR(50) NOT NULL,
    CONSTRAINT fk_programs_dept FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 4. student_profiles: Student-only academic details (no duplicated name/email)
CREATE TABLE student_profiles (
    student_id VARCHAR(30) PRIMARY KEY,
    user_id    INT NOT NULL UNIQUE,
    program_id INT NULL,
    section    VARCHAR(10) NULL,
    CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_student_profiles_program FOREIGN KEY (program_id) REFERENCES programs(program_id)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

-- 5. committee_profiles: Committee-only details (internal user_id link only)
CREATE TABLE committee_profiles (
    user_id  INT PRIMARY KEY,
    phone_no VARCHAR(20) NULL,
    CONSTRAINT fk_committee_profiles_user FOREIGN KEY (user_id) REFERENCES users(user_id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. scholarships: Core scholarship details (eligibility rules remain in Java code)
CREATE TABLE scholarships (
    scholarship_id   INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    scholarship_type VARCHAR(30)  NOT NULL,
    amount           DECIMAL(10,2) NOT NULL
) ENGINE=InnoDB;

-- 7. applications: One row per student application for one scholarship
CREATE TABLE applications (
    application_id  INT AUTO_INCREMENT PRIMARY KEY,
    student_id      VARCHAR(30) NOT NULL,
    scholarship_id  INT NOT NULL,
    submission_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status          ENUM('Submitted', 'Under Review', 'Completed') NOT NULL DEFAULT 'Submitted',
    cgpa            DECIMAL(3,2) NOT NULL,
    family_income   DECIMAL(10,2) NULL,
    monthly_bills   DECIMAL(10,2) NULL,
    sibling_count   VARCHAR(12) NULL,
    is_orphan       BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_applications_cgpa CHECK (cgpa >= 0.00 AND cgpa <= 4.00),
    CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES student_profiles(student_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_applications_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 8. documents: File references for each application document
CREATE TABLE documents (
    document_id    INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    document_type  VARCHAR(30) NOT NULL,
    file_path      VARCHAR(250) NOT NULL,
    CONSTRAINT uq_documents_app_type UNIQUE (application_id, document_type),
    CONSTRAINT fk_documents_application FOREIGN KEY (application_id) REFERENCES applications(application_id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- 9. feedback: Committee review entries (decision is stored here, workflow stage in applications.status)
CREATE TABLE feedback (
    feedback_id    INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    user_id        INT NOT NULL,
    reviewed_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision       VARCHAR(20) NOT NULL,
    reason         VARCHAR(255) NULL,
    CONSTRAINT uq_feedback_app_user UNIQUE (application_id, user_id),
    CONSTRAINT fk_feedback_application FOREIGN KEY (application_id) REFERENCES applications(application_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_feedback_committee FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 10. scholarship_awards: Links an awarded application to its award date
CREATE TABLE scholarship_awards (
    award_id       INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    award_date     DATE NOT NULL,
    CONSTRAINT fk_awards_application FOREIGN KEY (application_id) REFERENCES applications(application_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 11. advertisements: Active scholarship notices posted by committee members
CREATE TABLE advertisements (
    advertisement_id INT AUTO_INCREMENT PRIMARY KEY,
    scholarship_id   INT NOT NULL,
    user_id          INT NOT NULL,
    start_date       DATE NOT NULL,
    end_date         DATE NOT NULL,
    CONSTRAINT chk_advertisements_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_advertisements_scholarship FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_advertisements_committee FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- Seed Data for Testing Submit Application, Track Application & View Feedback
-- ============================================================================

INSERT INTO departments (dept_id, name) VALUES
    (1, 'Computer Science');

INSERT INTO programs (program_id, dept_id, name) VALUES
    (1, 1, 'BS'),
    (2, 1, 'MS'),
    (3, 1, 'MPhil'),
    (4, 1, 'PhD');

-- Demo account password hashes are placeholders for schema testing (never plain text)
INSERT INTO users (user_id, name, email, role, password_salt, password_hash) VALUES
    (1, 'Scholarship Committee', 'committee@university.edu', 'Committee Member', 'demo_salt_cm1', 'demo_hash_cm1_replace_via_auth'),
    (2, 'Ali Khan',              'ali.khan@university.edu',  'Student',          'demo_salt_s1',  'demo_hash_s1_replace_via_auth'),
    (3, 'Sara Ahmed',            'sara.ahmed@university.edu','Student',          'demo_salt_s2',  'demo_hash_s2_replace_via_auth'),
    (4, 'Bilal Tariq',           'bilal.tariq@university.edu','Student',         'demo_salt_s3',  'demo_hash_s3_replace_via_auth'),
    (5, 'Ayesha Siddiqui',       'ayesha.siddiqui@university.edu','Student',     'demo_salt_s4',  'demo_hash_s4_replace_via_auth'),
    (6, 'Zainab Raza',           'zainab.raza@university.edu','Student',         'demo_salt_s5',  'demo_hash_s5_replace_via_auth');

INSERT INTO committee_profiles (user_id, phone_no) VALUES
    (1, '051-0000001');

INSERT INTO student_profiles (student_id, user_id, program_id, section) VALUES
    ('S-2026-014', 2, 1, 'Morning'),
    ('S-2026-015', 3, 1, 'Morning'),
    ('S-2026-016', 4, 1, 'Morning'),
    ('S-2026-017', 5, 1, 'Morning'),
    ('S-2026-010', 6, 1, 'Morning');

INSERT INTO scholarships (scholarship_id, name, scholarship_type, amount) VALUES
    (1001, 'Need Based Scholarship BS',     'Need based',  50000.00),
    (1002, 'Merit Based Scholarship BS',    'Merit based', 75000.00),
    (1003, 'Need Based Support Grant MS',   'Need based',  80000.00),
    (1004, 'Research Merit Fellowship PhD', 'Merit based', 120000.00),
    (1005, 'Winter Financial Aid MPhil',    'Need based',  60000.00);

INSERT INTO advertisements (advertisement_id, scholarship_id, user_id, start_date, end_date) VALUES
    (1, 1001, 1, '2026-10-01', '2026-12-30'),
    (2, 1002, 1, '2026-10-05', '2026-12-30'),
    (3, 1003, 1, '2026-10-08', '2026-12-30'),
    (4, 1004, 1, '2026-10-10', '2026-12-30');
-- Note: scholarship 1005 has no advertisement row, so it stays hidden from students (FR-13).

INSERT INTO applications (application_id, student_id, scholarship_id, submission_date, status, cgpa, family_income, monthly_bills, sibling_count, is_orphan) VALUES
    (5001, 'S-2026-014', 1001, '2026-10-15 10:15:00', 'Submitted',    3.65, 42000.00, 12000.00, '2', FALSE),
    (5002, 'S-2026-015', 1002, '2026-10-16 09:30:00', 'Completed',    3.92, NULL,     NULL,     '1', FALSE),
    (5003, 'S-2026-016', 1001, '2026-10-17 11:00:00', 'Under Review', 3.78, 38500.00, 10500.00, '3', FALSE),
    (5004, 'S-2026-017', 1002, '2026-10-18 14:20:00', 'Completed',    3.84, 65000.00, 15000.00, '2', FALSE),
    (5006, 'S-2026-014', 1002, '2026-10-12 08:45:00', 'Completed',    3.65, 42000.00, NULL,     '2', FALSE);

INSERT INTO documents (document_id, application_id, document_type, file_path) VALUES
    (9001, 5001, 'Marksheets/Degree', 'ali_khan_marksheet.pdf'),
    (9002, 5001, 'Bills',             'utility_bills_oct.pdf'),
    (9003, 5001, 'ID Card',           'student_id_5001.pdf'),
    (9004, 5001, 'Income Slip',       'father_income_slip.docx'),
    (9005, 5002, 'Marksheets/Degree', 'sara_transcript_sem4.pdf'),
    (9007, 5002, 'ID Card',           'student_id_5002.pdf'),
    (9009, 5003, 'Marksheets/Degree', 'bilal_marksheet.pdf'),
    (9010, 5003, 'Bills',             'electricity_gas_bills.pdf'),
    (9011, 5003, 'ID Card',           'bilal_id_card.pdf'),
    (9013, 5004, 'Marksheets/Degree', 'ayesha_semester_result.docx'),
    (9014, 5004, 'Bills',             'home_utility_bill.pdf'),
    (9015, 5004, 'ID Card',           'ayesha_student_card.pdf'),
    (9016, 5004, 'Income Slip',       'income_statement.pdf'),
    (9017, 5006, 'Marksheets/Degree', 'ali_merit_transcript.pdf'),
    (9019, 5006, 'ID Card',           'student_id_5001.pdf');

INSERT INTO feedback (feedback_id, application_id, user_id, reviewed_at, decision, reason) VALUES
    (7002, 5002, 1, '2026-10-24 12:00:00', 'Approved',     'Selected for Merit Based Scholarship BS. Maintain >= 3.50 CGPA each semester.'),
    (7003, 5003, 1, '2026-10-19 15:30:00', 'Incomplete',   'Upload missing Father/Guardian Income Slip in PDF or DOCX format to proceed.'),
    (7004, 5004, 1, '2026-10-25 16:00:00', 'Not Approved', 'Competition seats were filled by higher merit rank; strengthen project portfolio for next cycle.'),
    (7005, 5006, 1, '2026-10-22 10:15:00', 'Not Approved', 'Minimum CGPA 3.70 is required for Merit Based Scholarship BS; consider Need Based instead.');

INSERT INTO scholarship_awards (award_id, application_id, award_date) VALUES
    (1, 5002, '2026-10-25');
