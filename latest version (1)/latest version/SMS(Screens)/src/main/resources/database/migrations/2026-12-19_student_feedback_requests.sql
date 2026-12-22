USE sms_db;

CREATE TABLE IF NOT EXISTS feedback_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    application_id INT NOT NULL,
    request_text TEXT NOT NULL,
    status ENUM('Pending', 'Responded') NOT NULL DEFAULT 'Pending',
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_requests_application
        FOREIGN KEY (application_id) REFERENCES applications(application_id)
);
