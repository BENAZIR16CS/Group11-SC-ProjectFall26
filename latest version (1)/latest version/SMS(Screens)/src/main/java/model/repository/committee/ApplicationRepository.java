package model.repository.committee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.database.DatabaseConnection;
import model.domain.committee.ApplicationDomain;
import model.domain.committee.StudentDomain;
import model.domain.committee.SupportingDocumentDomain;

/** Loads submitted applications and saves document-review decisions. */
public final class ApplicationRepository {

    /** Reads each application with its student, scholarship, program, and uploaded files. */
    public List<ApplicationDomain> findAllForReview() throws SQLException {
        String sql = "SELECT a.application_id, CONCAT('APP-', LPAD(a.application_id, 6, '0')) AS application_number, "
                + "a.submission_date AS submitted_at, a.status, "
                + "a.cgpa, a.family_income, a.monthly_bills, a.sibling_count, a.is_orphan, "
                + "COALESCE((SELECT f.reason FROM feedback f WHERE f.application_id = a.application_id "
                + "AND f.decision <> 'Interview Feedback' ORDER BY f.reviewed_at DESC, f.feedback_id DESC LIMIT 1), '') AS feedback_reason, "
                + "sp.student_id AS registration_number, u.name AS full_name, "
                + "COALESCE(p.name, 'Program not assigned') AS program_name, s.name AS scholarship_name "
                + "FROM applications a JOIN student_profiles sp ON sp.student_id = a.student_id "
                + "JOIN users u ON u.user_id = sp.user_id LEFT JOIN programs p ON p.program_id = sp.program_id "
                + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id ORDER BY a.submission_date, a.application_id";
        List<ApplicationDomain> applications = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                StudentDomain student = new StudentDomain(rows.getString("registration_number"),
                        rows.getString("full_name"), rows.getString("program_name"));
                ApplicationDomain application = new ApplicationDomain(rows.getInt("application_id"),
                        rows.getString("application_number"), rows.getString("scholarship_name"),
                        rows.getTimestamp("submitted_at").toLocalDateTime().toLocalDate(), student);
                application.setStatus(rows.getString("status"));
                application.setCgpa(rows.getBigDecimal("cgpa"));
                application.setFamilyIncome(rows.getBigDecimal("family_income"));
                application.setMonthlyBills(rows.getBigDecimal("monthly_bills"));
                application.setSiblingCount(rows.getString("sibling_count"));
                application.setOrphan(rows.getBoolean("is_orphan"));
                application.setFeedbackReason(rows.getString("feedback_reason"));
                applications.add(application);
            }
            // Close the application result before querying its documents on the same connection.
            for (ApplicationDomain application : applications) loadDocuments(connection, application);
        }
        return applications;
    }

    /** Saves document review, application lifecycle, and feedback history atomically. */
    public void saveReview(ApplicationDomain application, List<String> statuses,
            String notes, String applicationStatus, String decision, int committeeUserId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                for (int i = 0; i < application.getDocuments().size(); i++) {
                    SupportingDocumentDomain document = application.getDocuments().get(i);
                    try (PreparedStatement statement = connection.prepareStatement(
                            "UPDATE documents SET review_status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP "
                                    + "WHERE application_id = ? AND document_type = ?")) {
                        statement.setString(1, statuses.get(i));
                        statement.setInt(2, committeeUserId);
                        statement.setInt(3, application.getApplicationId());
                        statement.setString(4, document.getDocumentType());
                        if (statement.executeUpdate() != 1) throw new SQLException("A listed document was not found in the database.");
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE applications SET status = ? WHERE application_id = ? "
                                + "AND status IN ('Submitted', 'Needs Correction', 'Completed')")) {
                    statement.setString(1, applicationStatus);
                    statement.setInt(2, application.getApplicationId());
                    if (statement.executeUpdate() != 1) throw new SQLException("This application has already been reviewed.");
                }
                if ("Approved".equalsIgnoreCase(decision)) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO scholarship_awards (student_id, application_id, award_date) "
                                    + "VALUES (?, ?, CURRENT_DATE)")) {
                        statement.setString(1, application.getStudent().getRegistrationNumber());
                        statement.setInt(2, application.getApplicationId());
                        statement.executeUpdate();
                    }
                }
                // Feedback is a review record. Keep its decision and reason out of applications.
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO feedback (application_id, user_id, decision, reason) "
                                + "VALUES (?, ?, ?, ?)")) {
                    statement.setInt(1, application.getApplicationId());
                    statement.setInt(2, committeeUserId);
                    statement.setString(3, decision);
                    statement.setString(4, notes == null || notes.trim().isEmpty() ? null : notes.trim());
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    /** Stores the full local path when an older record only contains the file name. */
    public void updateDocumentPath(ApplicationDomain application, SupportingDocumentDomain document,
            String fullPath) throws SQLException {
        String sql = "UPDATE documents SET file_path = ? WHERE application_id = ? AND document_type = ?";
        try (Connection connection = DatabaseConnection.open();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fullPath);
            statement.setInt(2, application.getApplicationId());
            statement.setString(3, document.getDocumentType());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Could not save the document's file location.");
            }
        }
    }

    /** Reads one application's documents while reusing the open database connection. */
    private void loadDocuments(Connection connection, ApplicationDomain application) throws SQLException {
        String sql = "SELECT document_type, file_path, review_status FROM documents WHERE application_id = ? ORDER BY document_id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, application.getApplicationId());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    SupportingDocumentDomain document = new SupportingDocumentDomain(
                            rows.getString("document_type"), rows.getString("file_path"));
                    document.setReviewStatus(rows.getString("review_status"));
                    application.addDocument(document);
                }
            }
        }
    }
}
