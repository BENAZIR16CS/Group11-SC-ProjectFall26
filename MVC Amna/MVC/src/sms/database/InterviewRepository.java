package sms.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import sms.common.DatabaseConnection;
import sms.domain.ApplicationDomain;
import sms.domain.InterviewAssessmentDomain;
import sms.domain.InterviewScheduleDomain;
import sms.domain.StudentDomain;

/** Stores interview slots and assessments, and loads them for Schedule and Conduct screens. */
public final class InterviewRepository {

    /** Loads applications whose uploaded documents are all verified and any saved interview slot. */
    public List<InterviewScheduleDomain> findVerifiedApplications() throws SQLException {
        String sql = "SELECT a.application_id, a.application_number, a.submitted_at, a.status, "
                + "sp.registration_number, u.full_name, p.name AS program_name, s.name AS scholarship_name, "
                + "i.interview_id, i.starts_at, i.status AS interview_status "
                + "FROM applications a JOIN student_profiles sp ON sp.registration_number = a.registration_number "
                + "JOIN users u ON u.user_id = sp.user_id JOIN programs p ON p.program_id = sp.program_id "
                + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
                + "LEFT JOIN interviews i ON i.application_id = a.application_id "
                + "WHERE a.status = 'Completed' "
                + "AND EXISTS (SELECT 1 FROM documents d WHERE d.application_id = a.application_id) "
                + "AND NOT EXISTS (SELECT 1 FROM documents d WHERE d.application_id = a.application_id "
                + "AND d.review_status <> 'Verified') "
                + "ORDER BY a.submitted_at, a.application_id";
        List<InterviewScheduleDomain> applicants = new ArrayList<>();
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
                InterviewScheduleDomain interview = new InterviewScheduleDomain(application);
                Timestamp start = rows.getTimestamp("starts_at");
                if (start != null) {
                    interview.setDatabaseInterviewId(rows.getInt("interview_id"));
                    interview.loadSavedSlot(start.toLocalDateTime(), rows.getString("interview_status"));
                }
                applicants.add(interview);
            }
        }
        return applicants;
    }

    /** Loads saved interviews and assessments for the Conduct screen. */
    public List<InterviewScheduleDomain> findInterviewsToConduct() throws SQLException {
        String sql = "SELECT a.application_id, a.application_number, a.submitted_at, a.status AS application_status, "
                + "sp.registration_number, u.full_name, p.name AS program_name, s.name AS scholarship_name, "
                + "i.interview_id, i.starts_at, i.status AS interview_status, ia.attendance, ia.notes "
                + "FROM interviews i JOIN applications a ON a.application_id = i.application_id "
                + "JOIN student_profiles sp ON sp.registration_number = a.registration_number "
                + "JOIN users u ON u.user_id = sp.user_id JOIN programs p ON p.program_id = sp.program_id "
                + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
                + "LEFT JOIN interview_assessments ia ON ia.interview_id = i.interview_id "
                + "ORDER BY i.starts_at, a.application_id";
        List<InterviewScheduleDomain> interviews = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                StudentDomain student = new StudentDomain(rows.getString("registration_number"),
                        rows.getString("full_name"), rows.getString("program_name"));
                ApplicationDomain application = new ApplicationDomain(rows.getInt("application_id"),
                        rows.getString("application_number"), rows.getString("scholarship_name"),
                        rows.getTimestamp("submitted_at").toLocalDateTime().toLocalDate(), student);
                application.setStatus(rows.getString("application_status"));
                InterviewScheduleDomain interview = new InterviewScheduleDomain(application);
                interview.setDatabaseInterviewId(rows.getInt("interview_id"));
                interview.loadSavedSlot(rows.getTimestamp("starts_at").toLocalDateTime(), rows.getString("interview_status"));
                if (rows.getString("attendance") != null) {
                    loadAssessment(connection, interview, rows.getString("attendance"), rows.getString("notes"));
                }
                interviews.add(interview);
            }
        }
        return interviews;
    }

    /** Saves all newly calculated 15-minute interview slots in one database transaction. */
    public void saveSchedule(List<InterviewScheduleDomain> applicants, List<java.time.LocalDateTime> times)
            throws SQLException {
        String insert = "INSERT INTO interviews (application_id, committee_id, starts_at, ends_at, status) "
                + "VALUES (?, NULL, ?, ?, 'Scheduled') ON DUPLICATE KEY UPDATE "
                + "starts_at = VALUES(starts_at), ends_at = VALUES(ends_at), status = 'Scheduled'";
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                for (int i = 0; i < applicants.size(); i++) {
                    InterviewScheduleDomain interview = applicants.get(i);
                    try (PreparedStatement statement = connection.prepareStatement(insert)) {
                        statement.setInt(1, interview.getApplication().getApplicationId());
                        statement.setTimestamp(2, Timestamp.valueOf(times.get(i)));
                        statement.setTimestamp(3, Timestamp.valueOf(times.get(i).plusMinutes(15)));
                        statement.executeUpdate();
                    }
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    /** Persists the launched state before the assessment dialog can be saved. */
    public void updateInterviewStatus(InterviewScheduleDomain interview, String status, String expectedStatus) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE interviews SET status = ? WHERE interview_id = ? AND status = ?")) {
                    statement.setString(1, status);
                    statement.setInt(2, interview.getDatabaseInterviewId());
                    statement.setString(3, expectedStatus);
                    if (statement.executeUpdate() != 1) throw new SQLException("This interview is no longer scheduled.");
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    /** Saves attendance, notes, and the three criterion scores as one atomic assessment. */
    public void saveAssessment(InterviewScheduleDomain interview, InterviewAssessmentDomain assessment)
            throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                int assessmentId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO interview_assessments (interview_id, committee_id, attendance, notes) "
                                + "VALUES (?, NULL, ?, ?) ON DUPLICATE KEY UPDATE "
                                + "attendance = VALUES(attendance), notes = VALUES(notes), "
                                + "assessed_at = CURRENT_TIMESTAMP")) {
                    statement.setInt(1, interview.getDatabaseInterviewId());
                    statement.setString(2, assessment.wasAttended() ? "Attended" : "Absent / Not Joined");
                    statement.setString(3, assessment.getNotes());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT assessment_id FROM interview_assessments WHERE interview_id = ?")) {
                    statement.setInt(1, interview.getDatabaseInterviewId());
                    try (ResultSet row = statement.executeQuery()) {
                        if (!row.next()) throw new SQLException("Could not find the saved assessment row.");
                        assessmentId = row.getInt(1);
                    }
                }
                String[] criteria = {"Subject Knowledge", "Communication", "Problem Solving"};
                int[] values = assessment.getScores();
                for (int i = 0; i < criteria.length; i++) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO interview_assessment_scores "
                                    + "(assessment_id, criterion_name, awarded_score, maximum_score) VALUES (?, ?, ?, 10) "
                                    + "ON DUPLICATE KEY UPDATE awarded_score = VALUES(awarded_score)")) {
                        statement.setInt(1, assessmentId);
                        statement.setString(2, criteria[i]);
                        statement.setInt(3, values[i]);
                        statement.executeUpdate();
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE interviews SET status = ? WHERE interview_id = ?")) {
                    statement.setString(1, assessment.wasAttended() ? "Interview Taken" : "Absent / Not Joined");
                    statement.setInt(2, interview.getDatabaseInterviewId());
                    statement.executeUpdate();
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    private void loadAssessment(Connection connection, InterviewScheduleDomain interview,
            String attendance, String notes) throws SQLException {
        int assessmentId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT assessment_id FROM interview_assessments WHERE interview_id = ?")) {
            statement.setInt(1, interview.getDatabaseInterviewId());
            try (ResultSet row = statement.executeQuery()) { row.next(); assessmentId = row.getInt(1); }
        }
        int[] scores = new int[3];
        String[] criteria = {"Subject Knowledge", "Communication", "Problem Solving"};
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT criterion_name, awarded_score FROM interview_assessment_scores WHERE assessment_id = ?")) {
            statement.setInt(1, assessmentId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    for (int i = 0; i < criteria.length; i++) {
                        if (criteria[i].equals(rows.getString("criterion_name"))) scores[i] = rows.getInt("awarded_score");
                    }
                }
            }
        }
        interview.saveAssessment(new InterviewAssessmentDomain("Attended".equals(attendance), scores, notes));
    }
}
