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

CREATE TABLE IF NOT EXISTS programs (
    program_id INT AUTO_INCREMENT PRIMARY KEY,
    dept_id INT NOT NULL,
    name VARCHAR(50) NOT NULL,
    CONSTRAINT uq_program_department_name UNIQUE (dept_id, name),
    CONSTRAINT fk_programs_department
        FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);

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

CREATE TABLE IF NOT EXISTS scholarships (
    scholarship_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    scholarship_type VARCHAR(30) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    CONSTRAINT chk_scholarship_amount CHECK (amount >= 0)
);

CREATE TABLE IF NOT EXISTS applications (
    application_id INT AUTO_INCREMENT PRIMARY KEY,
    student_id VARCHAR(30) NOT NULL,
    scholarship_id INT NOT NULL,
    submission_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('Submitted', 'Under Review', 'Completed') NOT NULL DEFAULT 'Submitted',
    cgpa DECIMAL(3,2) NOT NULL,
    family_income DECIMAL(10,2) NULL,
    monthly_bills DECIMAL(10,2) NULL,
    sibling_count VARCHAR(12) NULL,
    is_orphan BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_applications_student
        FOREIGN KEY (student_id) REFERENCES student_profiles(student_id),
    CONSTRAINT fk_applications_scholarship
        FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id),
    CONSTRAINT chk_applications_cgpa CHECK (cgpa BETWEEN 0.00 AND 4.00)
);

CREATE TABLE IF NOT EXISTS documents (
    document_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    document_type VARCHAR(30) NOT NULL,
    file_path VARCHAR(250) NOT NULL,
    CONSTRAINT fk_documents_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id)
);

CREATE TABLE IF NOT EXISTS feedback (
    feedback_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    user_id INT NOT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision VARCHAR(20) NOT NULL,
    reason VARCHAR(255) NULL,
    CONSTRAINT fk_feedback_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id),
    CONSTRAINT fk_feedback_committee_user
        FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id)
);

CREATE TABLE IF NOT EXISTS scholarship_awards (
    award_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL UNIQUE,
    award_date DATE NOT NULL,
    CONSTRAINT fk_awards_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id)
);

CREATE TABLE IF NOT EXISTS advertisements (
    advertisement_id INT AUTO_INCREMENT PRIMARY KEY,
    scholarship_id INT NOT NULL,
    user_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    CONSTRAINT fk_advertisements_scholarship
        FOREIGN KEY (scholarship_id) REFERENCES scholarships(scholarship_id),
    CONSTRAINT fk_advertisements_committee_user
        FOREIGN KEY (user_id) REFERENCES committee_profiles(user_id),
    CONSTRAINT chk_advertisements_date_range CHECK (end_date >= start_date)
);
