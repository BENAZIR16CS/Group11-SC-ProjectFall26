USE sms_db;

-- Track the category through its own normalized relationship instead of
-- duplicating category_id on applications. This permits one application per
-- category for students eligible for both categories.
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

-- Existing duplicate same-category records are preserved; the first submitted
-- record becomes the category's tracked submission. New duplicates are blocked.
INSERT IGNORE INTO student_category_submissions (student_id, category_id, application_id)
SELECT a.student_id, s.category_id, a.application_id
FROM applications a
JOIN scholarships s ON s.scholarship_id = a.scholarship_id
ORDER BY a.submission_date, a.application_id;
