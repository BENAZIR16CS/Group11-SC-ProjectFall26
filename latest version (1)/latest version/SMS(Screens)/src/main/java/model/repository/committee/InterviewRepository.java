package model.repository.committee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import model.database.DatabaseConnection;
import model.domain.committee.ApplicationDomain;
import model.domain.committee.InterviewAssessmentDomain;
import model.domain.committee.InterviewScheduleDomain;
import model.domain.committee.StudentDomain;

/** Stores interview slots and assessments, and loads them for Schedule and Conduct screens. */
public final class InterviewRepository {

    /** Loads applications whose uploaded documents are all verified and any saved interview slot. */
    public List<InterviewScheduleDomain> findVerifiedApplications() throws SQLException {
        String sql = "SELECT a.application_id, CONCAT('APP-', LPAD(a.application_id, 6, '0')) AS application_number, "
                + "a.submission_date AS submitted_at, a.status, "
                + "sp.student_id AS registration_number, u.name AS full_name, "
                + "COALESCE(p.name, 'Program not assigned') AS program_name, s.name AS scholarship_name, "
                + "i.interview_id, i.starts_at, i.ends_at, i.status AS interview_status "
                + "FROM applications a JOIN student_profiles sp ON sp.student_id = a.student_id "
                + "JOIN users u ON u.user_id = sp.user_id LEFT JOIN programs p ON p.program_id = sp.program_id "
                + "JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
                + "LEFT JOIN interviews i ON i.application_id = a.application_id "
                + "WHERE a.status = 'Completed' "
                + "AND EXISTS (SELECT 1 FROM documents d WHERE d.application_id = a.application_id) "
                + "AND NOT EXISTS (SELECT 1 FROM documents d WHERE d.application_id = a.application_id "
                + "AND d.review_status <> 'Verified') "
                + "AND (i.interview_id IS NULL OR i.status = 'Scheduled') "
                + "ORDER BY a.submission_date, a.application_id";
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
                    Timestamp end = rows.getTimestamp("ends_at");
                    interview.loadSavedSlot(start.toLocalDateTime(), end == null ? null : end.toLocalDateTime(),
                            rows.getString("interview_status"));
                }
                applicants.add(interview);
            }
        }
        return applicants;
    }

    /** Loads saved interviews and assessments for the Conduct screen. */
    public List<InterviewScheduleDomain> findInterviewsToConduct() throws SQLException {
        String sql = "SELECT a.application_id, CONCAT('APP-', LPAD(a.application_id, 6, '0')) AS application_number, "
                + "a.submission_date AS submitted_at, a.status AS application_status, "
                + "sp.student_id AS registration_number, u.name AS full_name, "
                + "COALESCE(p.name, 'Program not assigned') AS program_name, s.name AS scholarship_name, "
                + "i.interview_id, i.starts_at, i.ends_at, i.status AS interview_status, ia.attendance, ia.notes "
                + "FROM interviews i JOIN applications a ON a.application_id = i.application_id "
                + "JOIN student_profiles sp ON sp.student_id = a.student_id "
                + "JOIN users u ON u.user_id = sp.user_id LEFT JOIN programs p ON p.program_id = sp.program_id "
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
                Timestamp endsAt = rows.getTimestamp("ends_at");
                interview.loadSavedSlot(rows.getTimestamp("starts_at").toLocalDateTime(),
                        endsAt == null ? null : endsAt.toLocalDateTime(), rows.getString("interview_status"));
                if (rows.getString("attendance") != null) {
                    loadAssessment(connection, interview, rows.getString("attendance"), rows.getString("notes"));
                }
                interviews.add(interview);
            }
        }
        return interviews;
    }

    /** Saves all newly calculated 15-minute interview slots in one database transaction. */
    public void saveSchedule(List<InterviewScheduleDomain> applicants, List<java.time.LocalDateTime> times,
            int committeeUserId) throws SQLException {
        if (committeeUserId <= 0) throw new SQLException("A signed-in committee member is required to save interview times.");
        String insert = "INSERT INTO interviews (application_id, committee_user_id, starts_at, ends_at, meeting_link, status) "
                + "VALUES (?, ?, ?, ?, ?, 'Scheduled') ON DUPLICATE KEY UPDATE "
                + "committee_user_id = VALUES(committee_user_id), starts_at = VALUES(starts_at), "
                + "ends_at = VALUES(ends_at), meeting_link = VALUES(meeting_link), status = 'Scheduled'";
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                rejectConflictingAppointments(connection, applicants, times, committeeUserId);
                for (int i = 0; i < applicants.size(); i++) {
                    InterviewScheduleDomain interview = applicants.get(i);
                    try (PreparedStatement statement = connection.prepareStatement(insert)) {
                        statement.setInt(1, interview.getApplication().getApplicationId());
                        if (committeeUserId > 0) statement.setInt(2, committeeUserId);
                        else statement.setNull(2, java.sql.Types.INTEGER);
                        statement.setTimestamp(3, Timestamp.valueOf(times.get(i)));
                        statement.setTimestamp(4, Timestamp.valueOf(times.get(i).plusMinutes(15)));
                        statement.setString(5, "https://meet.jit.si/SMS-Interview-" + interview.getApplication().getApplicationId()
                                + "-" + java.util.UUID.randomUUID().toString().substring(0, 8));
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

    /** Prevents a committee member from saving a slot that overlaps an existing appointment. */
    private void rejectConflictingAppointments(Connection connection,
            List<InterviewScheduleDomain> applicants, List<java.time.LocalDateTime> times,
            int committeeUserId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT 1 FROM interviews WHERE committee_user_id = ? AND starts_at < ? AND ends_at > ? ");
        if (!applicants.isEmpty()) {
            sql.append("AND application_id NOT IN (");
            for (int i = 0; i < applicants.size(); i++) sql.append(i == 0 ? "?" : ",?");
            sql.append(") ");
        }
        sql.append("LIMIT 1");
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < times.size(); i++) {
                int parameter = 1;
                statement.setInt(parameter++, committeeUserId);
                statement.setTimestamp(parameter++, Timestamp.valueOf(times.get(i).plusMinutes(15)));
                statement.setTimestamp(parameter++, Timestamp.valueOf(times.get(i)));
                for (InterviewScheduleDomain applicant : applicants) {
                    statement.setInt(parameter++, applicant.getApplication().getApplicationId());
                }
                try (ResultSet rows = statement.executeQuery()) {
                    if (rows.next()) {
                        throw new SQLException("This interview window overlaps another appointment for this committee member. Choose a different time.");
                    }
                }
            }
        }
    }

    /** Persists the launched state before the assessment dialog can be saved. */
    public void updateInterviewStatus(InterviewScheduleDomain interview, String status, String expectedStatus)
            throws SQLException {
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

    /** Starts only within the appointment window stored in MySQL, using the database clock. */
    public String startInterviewIfWindowOpen(InterviewScheduleDomain interview) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                String state;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT status, CASE WHEN CURRENT_TIMESTAMP < starts_at THEN 'EARLY' "
                                + "WHEN CURRENT_TIMESTAMP >= ends_at THEN 'ENDED' ELSE 'OPEN' END AS window_state "
                                + "FROM interviews WHERE interview_id = ? FOR UPDATE")) {
                    statement.setInt(1, interview.getDatabaseInterviewId());
                    try (ResultSet row = statement.executeQuery()) {
                        if (!row.next()) throw new SQLException("This interview schedule was not found in the database.");
                        if (!"Scheduled".equals(row.getString("status")))
                            throw new SQLException("This interview is no longer scheduled and cannot be started.");
                        state = row.getString("window_state");
                    }
                }
                if ("EARLY".equals(state))
                    throw new SQLException("This interview cannot be conducted yet. Start time: "
                            + interview.getInterviewStart() + ". Please launch it at the scheduled date and time.");
                if ("ENDED".equals(state))
                    throw new SQLException("This interview cannot be conducted because its scheduled time window has ended.");
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE interviews SET status = 'In Progress' WHERE interview_id = ? AND status = 'Scheduled' "
                                + "AND CURRENT_TIMESTAMP >= starts_at AND CURRENT_TIMESTAMP < ends_at")) {
                    update.setInt(1, interview.getDatabaseInterviewId());
                    if (update.executeUpdate() != 1)
                        throw new SQLException("The scheduled interview time changed. Refresh the roster and try again.");
                }
                connection.commit();
                return null;
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    /** Saves attendance, notes, and the three criterion scores as one atomic assessment. */
    public void saveAssessment(InterviewScheduleDomain interview, InterviewAssessmentDomain assessment,
            int committeeUserId, String studentRemarks) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                validateAssessmentWindow(connection, interview);
                int assessmentId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO interview_assessments (interview_id, committee_user_id, attendance, notes) "
                                + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE "
                                + "committee_user_id = VALUES(committee_user_id), attendance = VALUES(attendance), notes = VALUES(notes), "
                                + "assessed_at = CURRENT_TIMESTAMP")) {
                    statement.setInt(1, interview.getDatabaseInterviewId());
                    if (committeeUserId > 0) statement.setInt(2, committeeUserId);
                    else statement.setNull(2, java.sql.Types.INTEGER);
                    statement.setString(3, assessment.wasAttended() ? "Attended" : "Absent / Not Joined");
                    statement.setString(4, assessment.getNotes());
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
                String cleanStudentRemarks = studentRemarks == null ? "" : studentRemarks.trim();
                if (!cleanStudentRemarks.isEmpty()) {
                    if (committeeUserId <= 0) {
                        throw new SQLException("Sign in as a committee member before publishing feedback to a student.");
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO feedback (application_id, user_id, interview_assessment_id, decision, reason) "
                                    + "VALUES (?, ?, ?, 'Interview Feedback', ?) "
                                    + "ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), decision = VALUES(decision), "
                                    + "reason = VALUES(reason), reviewed_at = CURRENT_TIMESTAMP")) {
                        statement.setInt(1, interview.getApplication().getApplicationId());
                        statement.setInt(2, committeeUserId);
                        statement.setInt(3, assessmentId);
                        statement.setString(4, cleanStudentRemarks);
                        statement.executeUpdate();
                    }
                } else {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "DELETE FROM feedback WHERE interview_assessment_id = ?")) {
                        statement.setInt(1, assessmentId);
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

    /** Locks and validates the database schedule before writing any assessment data. */
    private void validateAssessmentWindow(Connection connection, InterviewScheduleDomain interview) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT status, CASE WHEN CURRENT_TIMESTAMP < starts_at THEN 'EARLY' "
                        + "WHEN CURRENT_TIMESTAMP >= ends_at THEN 'ENDED' ELSE 'OPEN' END AS window_state "
                        + "FROM interviews WHERE interview_id = ? FOR UPDATE")) {
            statement.setInt(1, interview.getDatabaseInterviewId());
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("This interview schedule was not found in the database.");
                if (!"In Progress".equals(row.getString("status")))
                    throw new SQLException("This interview is not in progress. Launch it during its scheduled time first.");
                String state = row.getString("window_state");
                if ("EARLY".equals(state))
                    throw new SQLException("The scheduled interview has not started yet. Assessment cannot be saved early.");
                if ("ENDED".equals(state))
                    throw new SQLException("The scheduled interview time window has ended. Assessment cannot be saved now.");
            }
        }
    }

    /** Persists decisions and awards together without changing the schema. */
    public void saveFinalSelection(List<InterviewScheduleDomain> rankedAttendees, int selectedCount,
            List<InterviewScheduleDomain> allInterviews, int committeeUserId) throws SQLException {
        if (committeeUserId <= 0) throw new SQLException("Sign in as a committee member first.");
        java.util.Set<Integer> selectedIds = new java.util.HashSet<>();
        for (int i = 0; i < Math.min(selectedCount, rankedAttendees.size()); i++)
            selectedIds.add(rankedAttendees.get(i).getApplication().getApplicationId());
        try (Connection c = DatabaseConnection.open()) {
            c.setAutoCommit(false);
            try {
                for (InterviewScheduleDomain interview : allInterviews) {
                    int id = interview.getApplication().getApplicationId();
                    String student;
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT student_id FROM applications WHERE application_id = ? FOR UPDATE")) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new SQLException("Application no longer exists.");
                            student = rs.getString(1);
                        }
                    }
                    boolean selected = selectedIds.contains(id);
                    String decision = selected ? "Approved" : "Rejected";
                    String previous = null;
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT decision FROM feedback WHERE application_id = ? "
                            + "AND decision IN ('Approved', 'Rejected') ORDER BY feedback_id DESC LIMIT 1")) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) { if (rs.next()) previous = rs.getString(1); }
                    }
                    if (previous != null && !previous.equals(decision))
                        throw new SQLException("A finalized decision already exists for an application. No changes were saved.");
                    if (selected) {
                        Integer awardApplication = null;
                        try (PreparedStatement ps = c.prepareStatement(
                                "SELECT application_id FROM scholarship_awards WHERE student_id = ? FOR UPDATE")) {
                            ps.setString(1, student);
                            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) awardApplication = rs.getInt(1); }
                        }
                        if (awardApplication != null && awardApplication != id)
                            throw new SQLException("A selected student already has an award for another application.");
                        if (awardApplication == null) {
                            try (PreparedStatement ps = c.prepareStatement(
                                    "INSERT INTO scholarship_awards (student_id, application_id, award_date) VALUES (?, ?, CURRENT_DATE)")) {
                                ps.setString(1, student);
                                ps.setInt(2, id);
                                ps.executeUpdate();
                            }
                        }
                    }
                    if (previous == null) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO feedback (application_id, user_id, decision, reason) VALUES (?, ?, ?, ?)")) {
                            ps.setInt(1, id);
                            ps.setInt(2, committeeUserId);
                            ps.setString(3, decision);
                            ps.setString(4, selected ? "Selected after interview based on the final score ranking."
                                : "Not selected after the committee finalized interview results.");
                            ps.executeUpdate();
                        }
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

        private void loadAssessment(Connection connection, InterviewScheduleDomain interview,
            String attendance, String notes) throws SQLException {
        int assessmentId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT assessment_id FROM interview_assessments WHERE interview_id = ?")) {
            statement.setInt(1, interview.getDatabaseInterviewId());
            try (ResultSet row = statement.executeQuery()) {
                row.next();
                assessmentId = row.getInt(1);
            }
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
