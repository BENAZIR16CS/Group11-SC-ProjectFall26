CREATE DATABASE IF NOT EXISTS sms_db;
USE sms_db;

-- Shared login accounts. Role-specific details live in profile tables.
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    role VARCHAR(30) NOT NULL,
    password_salt VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    CONSTRAINT chk_users_role
        CHECK (role IN ('Student', 'Committee Member'))
);

CREATE TABLE IF NOT EXISTS departments (
    dept_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS program_levels (
    program_level_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE,
    CONSTRAINT chk_program_level_name
        CHECK (name IN ('BS', 'MS', 'MPhil', 'Associate Degree', 'PhD'))
);

INSERT IGNORE INTO program_levels (name)
VALUES ('BS'), ('MS'), ('MPhil'), ('Associate Degree'), ('PhD');

CREATE TABLE IF NOT EXISTS programs (
    program_id INT AUTO_INCREMENT PRIMARY KEY,
    dept_id INT NOT NULL,
    program_level_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    CONSTRAINT uq_program_department_name UNIQUE (dept_id, name),
    CONSTRAINT fk_programs_department
        FOREIGN KEY (dept_id) REFERENCES departments(dept_id),
    CONSTRAINT fk_programs_program_level
        FOREIGN KEY (program_level_id) REFERENCES program_levels(program_level_id)
);

-- The student application form uses these program names for Computer Science.
-- Seed them so a selected program can be mapped to student_profiles.program_id.
INSERT IGNORE INTO departments (name) VALUES ('Computer Science');

INSERT IGNORE INTO programs (dept_id, program_level_id, name)
SELECT d.dept_id, pl.program_level_id, pl.name
FROM departments d
CROSS JOIN program_levels pl
WHERE d.name = 'Computer Science';

CREATE TABLE IF NOT EXISTS student_profiles (
    student_id VARCHAR(30) PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    program_id INT NULL,
    section VARCHAR(10) NULL,
    CONSTRAINT fk_student_profiles_user
        FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_student_profiles_program
        FOREIGN KEY (program_id) REFERENCES programs(program_id)
);

CREATE TABLE IF NOT EXISTS committee_profiles (
    user_id INT PRIMARY KEY,
    phone_no VARCHAR(20) NULL,
    CONSTRAINT fk_committee_profiles_user
        FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS scholarship_categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30) NOT NULL UNIQUE,
    CONSTRAINT chk_scholarship_category_name
        CHECK (name IN ('Need Based', 'Merit Based'))
);

INSERT IGNORE INTO scholarship_categories (name)
VALUES ('Need Based'), ('Merit Based');

CREATE TABLE IF NOT EXISTS scholarships (
    scholarship_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category_id INT NOT NULL,
    amount DECIMAL(10,2) NULL,
    details TEXT NULL,
    eligible_program_level_id INT NOT NULL,
    CONSTRAINT fk_scholarships_category
        FOREIGN KEY (category_id) REFERENCES scholarship_categories(category_id),
    CONSTRAINT fk_scholarships_program_level
        FOREIGN KEY (eligible_program_level_id) REFERENCES program_levels(program_level_id),
    CONSTRAINT chk_scholarship_amount CHECK (amount >= 0)
);

CREATE TABLE IF NOT EXISTS applications (
    application_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(30) NOT NULL,
    scholarship_id INT NOT NULL,
    submission_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('Submitted', 'Under Review', 'Needs Correction', 'Completed') NOT NULL DEFAULT 'Submitted',
    cgpa DECIMAL(3,2) NOT NULL,
    family_income DECIMAL(10,2) NULL,
    monthly_bills DECIMAL(10,2) NULL,
    sibling_count VARCHAR(12) NULL,
    total_family_members TINYINT UNSIGNED NULL,
    is_orphan BOOLEAN NOT NULL DEFAULT FALSE,
    awards TEXT NULL,
    skills TEXT NULL,
    applicant_statement TEXT NULL,
    CONSTRAINT uq_application_student_scholarship UNIQUE (student_id, scholarship_id),
    CONSTRAINT uq_application_id_student UNIQUE (application_id, student_id),
    CONSTRAINT fk_applications_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(student_id),
    CONSTRAINT fk_applications_scholarship
        FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id),
    CONSTRAINT chk_applications_cgpa CHECK (cgpa BETWEEN 0.00 AND 4.00),
    CONSTRAINT chk_applications_income CHECK (family_income IS NULL OR family_income >= 0),
    CONSTRAINT chk_applications_bills CHECK (monthly_bills IS NULL OR monthly_bills >= 0),
    CONSTRAINT chk_applications_family_members CHECK (total_family_members IS NULL OR total_family_members BETWEEN 1 AND 30)
);

-- Normalized bridge: each student may submit at most one application per
-- scholarship category, while a student eligible for both categories may apply once to each.
CREATE TABLE IF NOT EXISTS student_category_submissions (
    submission_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(30) NOT NULL,
    category_id INT NOT NULL,
    application_id INT NOT NULL UNIQUE,
    CONSTRAINT uq_student_category_submission UNIQUE (student_id, category_id),
    CONSTRAINT fk_category_submission_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(student_id),
    CONSTRAINT fk_category_submission_category
        FOREIGN KEY (category_id) REFERENCES scholarship_categories(category_id),
    CONSTRAINT fk_category_submission_application
        FOREIGN KEY (application_id, student_id) REFERENCES applications(application_id, student_id)
);

CREATE TABLE IF NOT EXISTS documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    document_type VARCHAR(30) NOT NULL,
    file_path VARCHAR(1000) NOT NULL,
    review_status VARCHAR(30) NOT NULL DEFAULT 'Not Reviewed',
    reviewed_by INT NULL,
    reviewed_at DATETIME NULL,
    CONSTRAINT uq_document_type_per_application UNIQUE (application_id, document_type),
    CONSTRAINT chk_document_review_status
        CHECK (review_status IN ('Not Reviewed', 'Verified', 'Needs Correction')),
    CONSTRAINT fk_documents_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id),
    CONSTRAINT fk_documents_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES committee_profiles(user_id)
);

CREATE TABLE IF NOT EXISTS scholarship_awards (
    award_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(30) NOT NULL UNIQUE,
    application_id INT NOT NULL UNIQUE,
    award_date DATE NOT NULL,
    CONSTRAINT fk_awards_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(student_id),
    CONSTRAINT fk_awards_application_student
        FOREIGN KEY (application_id, student_id) REFERENCES applications(application_id, student_id)
);

CREATE TABLE IF NOT EXISTS advertisements (
    advertisement_id INT AUTO_INCREMENT PRIMARY KEY,
    scholarship_id INT NOT NULL,
    user_id INT NOT NULL,
    poster_path VARCHAR(500) NOT NULL,
    opens_at DATETIME NOT NULL,
    deadline_at DATETIME NOT NULL,
    CONSTRAINT fk_advertisements_scholarship
        FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id),
    CONSTRAINT fk_advertisements_committee_user
        FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id),
    CONSTRAINT chk_advertisements_date_range CHECK (deadline_at > opens_at)
);

CREATE TABLE IF NOT EXISTS interviews (
    interview_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    committee_user_id INT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    meeting_link VARCHAR(500) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'Scheduled',
    CONSTRAINT chk_interview_status
        CHECK (status IN ('Scheduled', 'In Progress', 'Interview Taken', 'Absent / Not Joined')),
    CONSTRAINT chk_interview_time_range CHECK (ends_at > starts_at),
    CONSTRAINT fk_interviews_application FOREIGN KEY (application_id) REFERENCES applications(application_id),
    CONSTRAINT fk_interviews_committee FOREIGN KEY (committee_user_id) REFERENCES committee_profiles(user_id)
);

CREATE TABLE IF NOT EXISTS interview_assessments (
    assessment_id INT AUTO_INCREMENT PRIMARY KEY,
    interview_id INT NOT NULL UNIQUE,
    committee_user_id INT NULL,
    attendance VARCHAR(30) NOT NULL,
    notes TEXT NULL,
    assessed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_interview_attendance
        CHECK (attendance IN ('Attended', 'Absent / Not Joined')),
    CONSTRAINT fk_interview_assessments_interview FOREIGN KEY (interview_id) REFERENCES interviews(interview_id),
    CONSTRAINT fk_interview_assessments_committee FOREIGN KEY (committee_user_id) REFERENCES committee_profiles(user_id)
);

CREATE TABLE IF NOT EXISTS interview_assessment_scores (
    score_id INT AUTO_INCREMENT PRIMARY KEY,
    assessment_id INT NOT NULL,
    criterion_name VARCHAR(60) NOT NULL,
    awarded_score INT NOT NULL,
    maximum_score INT NOT NULL DEFAULT 10,
    CONSTRAINT uq_assessment_criterion UNIQUE (assessment_id, criterion_name),
    CONSTRAINT chk_score_nonnegative CHECK (awarded_score >= 0),
    CONSTRAINT chk_score_within_max CHECK (maximum_score > 0 AND awarded_score <= maximum_score),
    CONSTRAINT chk_score_maximum CHECK (maximum_score = 10),
    CONSTRAINT fk_assessment_scores_assessment FOREIGN KEY (assessment_id) REFERENCES interview_assessments(assessment_id)
);

CREATE TABLE IF NOT EXISTS feedback (
    feedback_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    user_id INT NOT NULL,
    interview_assessment_id INT NULL UNIQUE,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision VARCHAR(30) NOT NULL,
    reason TEXT NULL,
    CONSTRAINT chk_feedback_decision
        CHECK (decision IN ('Verified', 'Needs Correction', 'Interview Feedback', 'Approved', 'Rejected', 'Not Approved', 'Incomplete', 'Needs Clarification')),
    CONSTRAINT fk_feedback_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id),
    CONSTRAINT fk_feedback_committee_user
        FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id),
    CONSTRAINT fk_feedback_interview_assessment
        FOREIGN KEY (interview_assessment_id) REFERENCES interview_assessments(assessment_id)
);

CREATE TABLE IF NOT EXISTS feedback_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    request_text TEXT NOT NULL,
    status ENUM('Pending', 'Responded') NOT NULL DEFAULT 'Pending',
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_requests_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id)
);
