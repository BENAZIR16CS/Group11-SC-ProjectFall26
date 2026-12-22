package model.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.database.DatabaseConnection;

/** Stores requests and committee replies using the existing feedback tables. */
public final class FeedbackRepository {
    public record ApplicationChoice(int id, String label) {
        @Override public String toString() { return label; }
    }
    public record PendingRequest(int id, String label, String message) {
        @Override public String toString() { return label; }
    }

    public List<ApplicationChoice> findFinalApplications(String studentId) throws SQLException {
        List<ApplicationChoice> results = new ArrayList<>();
        String sql = "SELECT a.application_id, s.name FROM applications a "
            + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
            + "WHERE a.student_id = ? AND EXISTS (SELECT 1 FROM feedback f "
            + "WHERE f.application_id = a.application_id AND f.decision IN ('Approved', 'Rejected')) "
            + "ORDER BY a.application_id DESC";
        try (Connection c = DatabaseConnection.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(new ApplicationChoice(rs.getInt(1),
                    "APP-" + String.format("%06d", rs.getInt(1)) + " · " + rs.getString(2)));
            }
        }
        return results;
    }

    public void request(int applicationId, String studentId, String message) throws SQLException {
        String sql = "INSERT INTO feedback_requests (application_id, request_text) "
            + "SELECT a.application_id, ? FROM applications a WHERE a.application_id = ? AND a.student_id = ? "
            + "AND EXISTS (SELECT 1 FROM feedback f WHERE f.application_id = a.application_id "
            + "AND f.decision IN ('Approved', 'Rejected'))";
        try (Connection c = DatabaseConnection.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, message);
            ps.setInt(2, applicationId);
            ps.setString(3, studentId);
            if (ps.executeUpdate() != 1) throw new SQLException("Choose one of your finalized applications.");
        }
    }

    public record RequestHistory(int id, String application, String request, String status, String reply) {
        @Override public String toString() { return application + " · " + status; }
    }

    public List<RequestHistory> history(String studentId) throws SQLException {
        List<RequestHistory> results = new ArrayList<>();
        String sql = "SELECT r.request_id, r.request_text, r.status, a.application_id, s.name, "
            + "CASE WHEN r.status = 'Responded' THEN (SELECT SUBSTRING(f.reason, CHAR_LENGTH(CONCAT('[Feedback request ', r.request_id, '] ')) + 1) FROM feedback f "
            + "WHERE f.application_id = a.application_id AND f.decision IN ('Approved', 'Rejected') "
            + "AND LEFT(f.reason, CHAR_LENGTH(CONCAT('[Feedback request ', r.request_id, '] '))) "
            + "= CONCAT('[Feedback request ', r.request_id, '] ') ORDER BY f.feedback_id DESC LIMIT 1) END AS reply "
            + "FROM feedback_requests r JOIN applications a ON a.application_id = r.application_id "
            + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
            + "WHERE a.student_id = ? ORDER BY r.request_id DESC";
        try (Connection c = DatabaseConnection.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(new RequestHistory(rs.getInt("request_id"),
                    "APP-" + String.format("%06d", rs.getInt("application_id")) + " · " + rs.getString("name"),
                    rs.getString("request_text"), rs.getString("status"), rs.getString("reply")));
            }
        }
        return results;
    }

    public List<PendingRequest> findPending() throws SQLException {
        List<PendingRequest> results = new ArrayList<>();
        String sql = "SELECT r.request_id, r.request_text, a.application_id, u.name, s.name AS scholarship "
            + "FROM feedback_requests r JOIN applications a ON a.application_id = r.application_id "
            + "JOIN student_profiles sp ON sp.student_id = a.student_id JOIN users u ON u.user_id = sp.user_id "
            + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
            + "WHERE r.status = 'Pending' ORDER BY r.requested_at, r.request_id";
        try (Connection c = DatabaseConnection.open(); PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) results.add(new PendingRequest(rs.getInt(1),
                rs.getString("name") + " · APP-" + String.format("%06d", rs.getInt("application_id"))
                + " · " + rs.getString("scholarship"), rs.getString("request_text")));
        }
        return results;
    }

    public void reply(int requestId, int committeeUserId, String message) throws SQLException {
        try (Connection c = DatabaseConnection.open()) {
            c.setAutoCommit(false);
            try {
                int applicationId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT application_id, status FROM feedback_requests WHERE request_id = ? FOR UPDATE")) {
                    ps.setInt(1, requestId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next() || !"Pending".equals(rs.getString("status")))
                            throw new SQLException("This request is no longer pending.");
                        applicationId = rs.getInt("application_id");
                    }
                }
                String decision;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT decision FROM feedback WHERE application_id = ? "
                        + "AND decision IN ('Approved', 'Rejected') ORDER BY feedback_id DESC LIMIT 1")) {
                    ps.setInt(1, applicationId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Finalize the application before replying.");
                        decision = rs.getString(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO feedback (application_id, user_id, decision, reason) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, applicationId);
                    ps.setInt(2, committeeUserId);
                    ps.setString(3, decision);
                    ps.setString(4, "[Feedback request " + requestId + "] " + message);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE feedback_requests SET status = 'Responded' WHERE request_id = ?")) {
                    ps.setInt(1, requestId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
