-- DEPRECATED: this demo script uses Amna's old separate schema. Do not run against sms_db.
-- The shared database uses the canonical columns documented in database/schema.sql.
-- Optional demo records for exercising the committee screens locally.
-- These are fictional records and do not create usable login accounts.
-- Run sms_schema.sql first. Re-running this script does not duplicate the listed records.

INSERT IGNORE INTO departments (name) VALUES ('Demo Department');

INSERT IGNORE INTO programs (department_id, program_level_id, name)
SELECT d.department_id, pl.program_level_id, sample.program_name
FROM departments d
JOIN (
    SELECT 'BS' AS level_name, 'BS Computer Science' AS program_name
    UNION ALL SELECT 'BS', 'BS Mathematics'
    UNION ALL SELECT 'MS/MPhil', 'MS Physics'
    UNION ALL SELECT 'Associate Degree', 'Associate Degree Chemistry'
) AS sample
JOIN program_levels pl ON pl.name = sample.level_name
WHERE d.name = 'Demo Department';

INSERT IGNORE INTO users (full_name, email, password_hash, password_salt, user_type) VALUES
    ('Areeba Khan', 'areeba.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'STUDENT'),
    ('Hamza Raza', 'hamza.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'STUDENT'),
    ('Zoya Ahmed', 'zoya.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'STUDENT'),
    ('Maham Siddiqui', 'maham.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'STUDENT'),
    ('Daniyal Shah', 'daniyal.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'STUDENT'),
    ('Demo Committee Member', 'committee.demo@example.invalid', 'DEMO_ACCOUNT_NOT_FOR_LOGIN', 'DEMO_ONLY', 'COMMITTEE');

INSERT IGNORE INTO student_profiles (registration_number, user_id, program_id, section)
SELECT sample.registration_number, u.user_id, p.program_id, sample.section
FROM (
    SELECT 'REG-1042' AS registration_number, 'areeba.demo@example.invalid' AS email, 'BS Computer Science' AS program_name, 'A' AS section
    UNION ALL SELECT 'REG-1043', 'hamza.demo@example.invalid', 'BS Mathematics', 'B'
    UNION ALL SELECT 'REG-1044', 'zoya.demo@example.invalid', 'MS Physics', 'A'
    UNION ALL SELECT 'REG-1045', 'maham.demo@example.invalid', 'Associate Degree Chemistry', 'A'
    UNION ALL SELECT 'REG-1046', 'daniyal.demo@example.invalid', 'BS Computer Science', 'C'
) AS sample
JOIN users u ON u.email = sample.email
JOIN departments d ON d.name = 'Demo Department'
JOIN programs p ON p.department_id = d.department_id AND p.name = sample.program_name;

INSERT IGNORE INTO committee_profiles (user_id, phone_number)
SELECT user_id, '000-000-0000' FROM users WHERE email = 'committee.demo@example.invalid';

INSERT IGNORE INTO scholarships (name, scholarship_type, eligible_program_level_id, details)
SELECT 'Need Based Scholarship', 'Need Based', program_level_id,
       'Demo scholarship record for testing the scholarship advertisement workflow.'
FROM program_levels;

INSERT INTO advertisements (scholarship_id, committee_id, poster_path, opens_at, deadline_at)
SELECT s.scholarship_id, cp.committee_id, 'demo-poster.png', NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY)
FROM scholarships s
JOIN program_levels pl ON pl.program_level_id = s.eligible_program_level_id
JOIN committee_profiles cp ON cp.user_id = (SELECT user_id FROM users WHERE email = 'committee.demo@example.invalid')
WHERE s.name = 'Need Based Scholarship' AND s.scholarship_type = 'Need Based' AND pl.name = 'BS'
AND NOT EXISTS (SELECT 1 FROM advertisements a WHERE a.scholarship_id = s.scholarship_id);

INSERT IGNORE INTO applications
    (application_number, registration_number, scholarship_id, submitted_at, status,
     cgpa, family_income, monthly_bills, sibling_count, is_orphan)
SELECT sample.application_number, sample.registration_number, s.scholarship_id, NOW(), 'Submitted',
       sample.cgpa, sample.family_income, sample.monthly_bills, sample.sibling_count, sample.is_orphan
FROM (
    SELECT 'QAU-APP-1042' AS application_number, 'REG-1042' AS registration_number, 3.70 AS cgpa, 65000.00 AS family_income, 18000.00 AS monthly_bills, '2' AS sibling_count, FALSE AS is_orphan
    UNION ALL SELECT 'QAU-APP-1043', 'REG-1043', 3.45, 72000.00, 21000.00, '3', FALSE
    UNION ALL SELECT 'QAU-APP-1044', 'REG-1044', 3.80, 58000.00, 16000.00, '1', FALSE
    UNION ALL SELECT 'QAU-APP-1045', 'REG-1045', 3.60, 50000.00, 14000.00, '4 or more', FALSE
    UNION ALL SELECT 'QAU-APP-1046', 'REG-1046', 3.25, 0.00, 0.00, '0', TRUE
) AS sample
JOIN student_profiles sp ON sp.registration_number = sample.registration_number
JOIN programs p ON p.program_id = sp.program_id
JOIN scholarships s ON s.name = 'Need Based Scholarship' AND s.scholarship_type = 'Need Based'
    AND s.eligible_program_level_id = p.program_level_id;

INSERT IGNORE INTO documents (application_id, document_type, file_path, review_status)
SELECT a.application_id, sample.document_type,
       CONCAT('demo-files/', REPLACE(a.application_number, 'QAU-APP-', ''), '/', sample.file_name),
       'Not Reviewed'
FROM applications a
CROSS JOIN (
    SELECT 'Academic Transcript / Marksheets' AS document_type, 'transcript.pdf' AS file_name
    UNION ALL SELECT 'CNIC / B-Form', 'identity.pdf'
    UNION ALL SELECT 'Family Income Proof', 'income-proof.pdf'
) AS sample
WHERE a.application_number LIKE 'QAU-APP-104%';
