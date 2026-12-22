package model.repository.student;

import model.database.DatabaseConnection;
import model.domain.student.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Data Tier / Repository (JDBC + shared MySQL database)
// Connects the 3 screens (Submit Application, Track Application, View Feedback)
// to the 11 normalized tables defined in schema.sql.
public class ScholarshipDataStore {

    private static ScholarshipDataStore instance;

    // Team decision in Version 2.0: eligibility rules remain in application code
    private static class EligibilityRule {
        final double minCgpa;

        EligibilityRule(double minCgpa) {
            this.minCgpa = minCgpa;
        }
    }

    private static final Map<Integer, EligibilityRule> ELIGIBILITY_RULES = new HashMap<>();
    static {
        ELIGIBILITY_RULES.put(1001, new EligibilityRule(2.50));
        ELIGIBILITY_RULES.put(1002, new EligibilityRule(3.70));
        ELIGIBILITY_RULES.put(1003, new EligibilityRule(2.75));
        ELIGIBILITY_RULES.put(1004, new EligibilityRule(3.75));
    }

    public ScholarshipDataStore() {
        // JDBC repository connects per query via DatabaseConnection.getConnection()
    }

    public static synchronized ScholarshipDataStore getInstance() {
        if (instance == null) {
            instance = new ScholarshipDataStore();
        }
        return instance;
    }

    public int peekNextApplicationId() {
        String sql = "SELECT COALESCE(AUTO_INCREMENT, 1) AS next_id FROM information_schema.TABLES "
            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'applications'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("next_id");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to read next Application ID from MySQL: " + e.getMessage(), e);
        }
        return 1;
    }

    public int allocateApplicationId() {
        // MySQL AUTO_INCREMENT assigns the real ID inside addApplication()
        return 0;
    }

    public int allocateDocumentId() {
        // MySQL AUTO_INCREMENT assigns the real document_id inside addApplication()
        return 0;
    }

    public int allocateFeedbackId() {
        return 0;
    }

    public List<Scholarship> getScholarships() {
        return getAdvertisedScholarships();
    }

    /** Returns the same database-backed program choices used by the committee form. */
    public List<String> getProgramOptions() {
        List<String> values = new ArrayList<>();
        String sql = "SELECT name FROM program_levels ORDER BY FIELD(name, 'BS', 'MS', 'MPhil', 'Associate Degree', 'PhD'), name";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) values.add(rs.getString("name"));
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load program choices from MySQL: " + e.getMessage(), e);
        }
        return values;
    }

    /** Returns the shared scholarship category lookup used by committee advertisements. */
    public List<String> getScholarshipCategoryOptions() {
        List<String> values = new ArrayList<>();
        String sql = "SELECT name FROM scholarship_categories ORDER BY name";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) values.add(rs.getString("name"));
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load scholarship categories from MySQL: " + e.getMessage(), e);
        }
        return values;
    }

    public List<Scholarship> getAdvertisedScholarships() {
        return queryScholarships(true);
    }

    /** Returns open and upcoming scholarships so students can preview future advertisements. */
    public List<Scholarship> getScholarshipListings() {
        return queryScholarships(false);
    }

    private List<Scholarship> queryScholarships(boolean openOnly) {
        List<Scholarship> list = new ArrayList<>();
        String sql =
            "SELECT s.scholarship_id, s.name, sc.name AS category_name, s.amount, s.details, "
          + "       pl.name AS program_name, a.poster_path, a.opens_at, a.deadline_at, "
          + "       DATE_FORMAT(a.opens_at, '%d/%m/%Y') AS start_str, "
          + "       DATE_FORMAT(a.deadline_at, '%d/%m/%Y') AS end_str "
          + "FROM scholarships s "
          + "INNER JOIN advertisements a ON s.scholarship_id = a.scholarship_id "
          + "INNER JOIN scholarship_categories sc ON sc.category_id = s.category_id "
          + "INNER JOIN program_levels pl ON pl.program_level_id = s.eligible_program_level_id "
          + "WHERE a.deadline_at >= CURRENT_TIMESTAMP "
          + (openOnly ? "AND a.opens_at <= CURRENT_TIMESTAMP " : "")
          + "ORDER BY a.opens_at ASC, a.deadline_at ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("scholarship_id");
                String name = rs.getString("name");
                String type = rs.getString("category_name");
                String program = rs.getString("program_name");
                BigDecimal amount = rs.getBigDecimal("amount");
                String startDate = rs.getString("start_str");
                String endDate = rs.getString("end_str");
                boolean currentlyOpen = !rs.getTimestamp("opens_at").toLocalDateTime()
                    .isAfter(java.time.LocalDateTime.now());

                EligibilityRule rule = ELIGIBILITY_RULES.getOrDefault(
                    id,
                    new EligibilityRule(2.50)
                );
                String savedDetails = rs.getString("details");
                String details = savedDetails == null ? "" : savedDetails.trim();
                if (amount != null) {
                    if (!details.isEmpty()) details += "\n";
                    details += "Award Amount: PKR " + amount.toPlainString();
                }

                list.add(new Scholarship(
                    id, name, type, program, startDate, endDate,
                    currentlyOpen ? "Advertised" : "Upcoming", rule.minCgpa, details,
                    rs.getString("poster_path")
                ));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load advertised scholarships from MySQL: " + e.getMessage(), e);
        }
        return list;
    }

    public Student findStudentById(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return null;
        }
        String sql =
            "SELECT sp.student_id, u.name, u.email, d.dept_id, d.name AS dept_name, "
          + "       p.name AS program_name, "
          + "       (SELECT a.cgpa FROM applications a WHERE a.student_id = sp.student_id ORDER BY a.submission_date DESC LIMIT 1) AS latest_cgpa, "
          + "       (SELECT a.family_income FROM applications a WHERE a.student_id = sp.student_id ORDER BY a.submission_date DESC LIMIT 1) AS latest_income, "
          + "       EXISTS ( "
          + "           SELECT 1 FROM scholarship_awards sa "
          + "           INNER JOIN applications a2 ON sa.application_id = a2.application_id "
          + "           WHERE a2.student_id = sp.student_id "
          + "       ) AS has_award "
          + "FROM student_profiles sp "
          + "INNER JOIN users u ON sp.user_id = u.user_id "
          + "LEFT JOIN programs p ON sp.program_id = p.program_id "
          + "LEFT JOIN departments d ON p.dept_id = d.dept_id "
          + "WHERE sp.student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    double cgpa = rs.getBigDecimal("latest_cgpa") != null
                        ? rs.getBigDecimal("latest_cgpa").doubleValue()
                        : 0.0;
                    String income = rs.getBigDecimal("latest_income") != null
                        ? "PKR " + rs.getBigDecimal("latest_income").toPlainString() + " / month"
                        : "";
                    String deptName = rs.getString("dept_name") != null ? rs.getString("dept_name") : "";
                    String progName = rs.getString("program_name") != null ? rs.getString("program_name") : "BS";
                    return new Student(
                        rs.getString("student_id"),
                        rs.getInt("dept_id"),
                        rs.getString("name"),
                        rs.getString("email"),
                        deptName,
                        progName,
                        cgpa,
                        income,
                        rs.getBoolean("has_award")
                    );
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load student profile from MySQL: " + e.getMessage(), e);
        }
        return null;
    }

    public boolean hasApprovedScholarship(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return false;
        }
        String sql =
            "SELECT 1 FROM scholarship_awards sa "
          + "INNER JOIN applications a ON sa.application_id = a.application_id "
          + "WHERE a.student_id = ? "
          + "UNION "
          + "SELECT 1 FROM feedback f "
          + "INNER JOIN applications a ON f.application_id = a.application_id "
          + "WHERE a.student_id = ? AND f.decision = 'Approved' "
          + "LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            ps.setString(2, studentId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to verify awarded scholarships: " + e.getMessage(), e);
        }
    }

    public boolean hasApplicationForScholarship(String studentId, int scholarshipId) {
        String sql = "SELECT 1 FROM applications WHERE student_id = ? AND scholarship_id = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            ps.setInt(2, scholarshipId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to check for a previous application: " + e.getMessage(), e);
        }
    }

    /** Returns whether this student already submitted an application in this category. */
    public boolean hasApplicationInCategory(String studentId, String category) {
        String sql = "SELECT 1 FROM student_category_submissions cs "
            + "JOIN scholarship_categories sc ON sc.category_id = cs.category_id "
            + "WHERE cs.student_id = ? AND sc.name = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId.trim());
            ps.setString(2, category.trim());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to check existing category applications: " + e.getMessage(), e);
        }
    }

    /** Confirms that the chosen database scholarship belongs to the selected category and is open. */
    public boolean isCurrentlyAvailableScholarshipInCategory(int scholarshipId, String category) {
        String sql = "SELECT 1 FROM scholarships s "
            + "JOIN scholarship_categories sc ON sc.category_id = s.category_id "
            + "JOIN advertisements a ON a.scholarship_id = s.scholarship_id "
            + "WHERE s.scholarship_id = ? AND sc.name = ? "
            + "AND a.opens_at <= CURRENT_TIMESTAMP AND a.deadline_at >= CURRENT_TIMESTAMP LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scholarshipId);
            ps.setString(2, category == null ? "" : category.trim());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to verify the selected scholarship category in MySQL: " + e.getMessage(), e);
        }
    }

    /** Stores the logged-in student's text request against their most recent application. */
    public void addFeedbackRequest(String studentId, String requestText) {
        if (studentId == null || studentId.trim().isEmpty()) {
            throw new IllegalArgumentException("A logged-in student is required to send a feedback request.");
        }
        String sql = "INSERT INTO feedback_requests (application_id, request_text) "
            + "SELECT application_id, ? FROM applications WHERE student_id = ? "
            + "ORDER BY submission_date DESC, application_id DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, requestText.trim());
            ps.setString(2, studentId.trim());
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("Submit an application before requesting feedback on its result.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to send your feedback request: " + e.getMessage(), e);
        }
    }

    public int addApplication(Application app) {
        if (app == null) throw new IllegalArgumentException("Application is required.");

        String insertAppSql =
            "INSERT INTO applications "
          + "(student_id, scholarship_id, status, cgpa, family_income, monthly_bills, sibling_count, total_family_members, is_orphan, awards, skills, applicant_statement) "
          + "SELECT ?, s.scholarship_id, 'Submitted', ?, ?, ?, ?, ?, ?, ?, ?, ? "
          + "FROM scholarships s "
          + "JOIN scholarship_categories sc ON sc.category_id = s.category_id "
          + "WHERE s.scholarship_id = ? AND sc.name = ? "
          + "AND EXISTS (SELECT 1 FROM advertisements a WHERE a.scholarship_id = s.scholarship_id "
          + "AND a.opens_at <= CURRENT_TIMESTAMP AND a.deadline_at >= CURRENT_TIMESTAMP)";

        String insertDocSql =
            "INSERT INTO documents (application_id, document_type, file_path) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            int generatedAppId;
            try {
                // Registration creates the student profile before the student chooses
                // a degree program. Save that selection so committee queries can show it.
                String updateProgramSql =
                    "UPDATE student_profiles sp "
                  + "JOIN programs p ON LOWER(TRIM(p.name)) = LOWER(?) "
                  + "JOIN departments d ON d.dept_id = p.dept_id AND LOWER(TRIM(d.name)) = LOWER(?) "
                  + "SET sp.program_id = p.program_id WHERE sp.student_id = ?";
                try (PreparedStatement profile = conn.prepareStatement(updateProgramSql)) {
                    profile.setString(1, app.getProgram());
                    profile.setString(2, app.getDepartment());
                    profile.setString(3, app.getStudentId());
                    profile.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(insertAppSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, app.getStudentId());
                    ps.setBigDecimal(2, new BigDecimal(app.getCgpa()));

                    BigDecimal income = parseCurrencyAmount(app.getFamilyIncome());
                    if (income != null) {
                        ps.setBigDecimal(3, income);
                    } else {
                        ps.setNull(3, Types.DECIMAL);
                    }
                    BigDecimal bills = parseCurrencyAmount(app.getMonthlyBills());
                    if (bills != null) ps.setBigDecimal(4, bills);
                    else ps.setNull(4, Types.DECIMAL);
                    if (app.getSiblingCount().isEmpty()) ps.setNull(5, Types.VARCHAR);
                    else ps.setString(5, app.getSiblingCount());
                    if (app.getTotalFamilyMembers() <= 0) ps.setNull(6, Types.TINYINT);
                    else ps.setInt(6, app.getTotalFamilyMembers());
                    ps.setBoolean(7, app.isOrphan());
                    if (app.getAwards().isEmpty()) ps.setNull(8, Types.LONGVARCHAR);
                    else ps.setString(8, app.getAwards());
                    if (app.getSkills().isEmpty()) ps.setNull(9, Types.LONGVARCHAR);
                    else ps.setString(9, app.getSkills());
                    if (app.getStatement().isEmpty()) ps.setNull(10, Types.LONGVARCHAR);
                    else ps.setString(10, app.getStatement());
                    ps.setInt(11, app.getScholarshipId());
                    ps.setString(12, app.getCategory());
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("The selected scholarship is no longer open under category '"
                            + app.getCategory() + "'. Refresh the scholarship list and try again.");
                    }
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated application_id.");
                        }
                        generatedAppId = keys.getInt(1);
                    }
                }

                String categorySubmissionSql =
                    "INSERT INTO student_category_submissions (student_id, category_id, application_id) "
                  + "SELECT a.student_id, sc.category_id, a.application_id "
                  + "FROM applications a JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
                  + "JOIN scholarship_categories sc ON sc.category_id = s.category_id "
                  + "WHERE a.application_id = ? AND a.student_id = ?";
                try (PreparedStatement categorySubmission = conn.prepareStatement(categorySubmissionSql)) {
                    categorySubmission.setInt(1, generatedAppId);
                    categorySubmission.setString(2, app.getStudentId());
                    if (categorySubmission.executeUpdate() != 1) {
                        throw new SQLException("Could not record the submitted scholarship category.");
                    }
                }

                try (PreparedStatement docPs = conn.prepareStatement(insertDocSql)) {
                    for (Document doc : app.getDocuments()) {
                        if (doc.isUploaded() && !doc.getFileName().trim().isEmpty()) {
                            docPs.setInt(1, generatedAppId);
                            docPs.setString(2, doc.getDocumentType());
                            docPs.setString(3, doc.getFileName());
                            docPs.addBatch();
                        }
                    }
                    docPs.executeBatch();
                }

                conn.commit();
                return generatedAppId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                if (hasApplicationInCategory(app.getStudentId(), app.getCategory())) {
                    throw new IllegalStateException("You have already submitted an application for the "
                        + app.getCategory() + " category.", e);
                }
                throw new IllegalStateException("You have already applied for this scholarship.", e);
            }
            throw new IllegalStateException("Unable to save application to MySQL: " + e.getMessage(), e);
        }
    }

    public List<Application> getApplications() {
        return queryApplications(null, null);
    }

    public List<Application> findApplicationsForStudent(String studentId, Integer optionalAppId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return queryApplications(studentId.trim(), optionalAppId);
    }

    private List<Application> queryApplications(String studentIdFilter, Integer appIdFilter) {
        List<Application> results = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT a.application_id, a.student_id, a.scholarship_id, "
          + "       u.name AS student_name, u.email, d.name AS dept_name, p.name AS program_name, "
          + "       s.name AS scholarship_name, sc.name AS scholarship_type, "
          + "       DATE_FORMAT(a.submission_date, '%d/%m/%Y') AS submitted_str, "
          + "       a.cgpa, a.family_income, a.monthly_bills, a.sibling_count, a.total_family_members, "
          + "       a.is_orphan, a.awards, a.skills, a.applicant_statement, a.status, "
          + "       f.decision AS feedback_decision, f.reason AS feedback_reason, "
          + "       DATE_FORMAT(COALESCE(f.reviewed_at, a.submission_date), '%d/%m/%Y') AS updated_str, "
          + "       i.starts_at AS interview_starts_at, i.ends_at AS interview_ends_at, i.meeting_link "
          + "FROM applications a "
          + "INNER JOIN student_profiles sp ON a.student_id = sp.student_id "
          + "INNER JOIN users u ON sp.user_id = u.user_id "
          + "LEFT JOIN programs p ON sp.program_id = p.program_id "
          + "LEFT JOIN departments d ON p.dept_id = d.dept_id "
          + "INNER JOIN scholarships s ON a.scholarship_id = s.scholarship_id "
          + "INNER JOIN scholarship_categories sc ON sc.category_id = s.category_id "
          + "LEFT JOIN feedback f ON f.application_id = a.application_id AND f.decision <> 'Interview Feedback' "
          + "  AND f.feedback_id = (SELECT MAX(f2.feedback_id) FROM feedback f2 "
          + "                      WHERE f2.application_id = a.application_id AND f2.decision <> 'Interview Feedback') "
          + "LEFT JOIN interviews i ON i.application_id = a.application_id "
          + "WHERE 1=1 "
        );

        if (studentIdFilter != null) {
            sql.append("AND a.student_id = ? ");
        }
        if (appIdFilter != null) {
            sql.append("AND a.application_id = ? ");
        }
        sql.append("ORDER BY a.application_id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int paramIdx = 1;
            if (studentIdFilter != null) {
                ps.setString(paramIdx++, studentIdFilter);
            }
            if (appIdFilter != null) {
                ps.setInt(paramIdx, appIdFilter);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int appId = rs.getInt("application_id");
                    String workflowStatus = rs.getString("status");
                    String decision = rs.getString("feedback_decision");
                    String displayStatus = mapDisplayStatus(workflowStatus, decision);
                    String remarks = rs.getString("feedback_reason") != null ? rs.getString("feedback_reason") : "";
                    String income = rs.getBigDecimal("family_income") != null
                        ? "PKR " + rs.getBigDecimal("family_income").toPlainString() + " / month"
                        : "N/A";
                    List<Document> docs = loadDocumentsForApplication(conn, appId);

                    Application application = new Application(
                        appId,
                        rs.getString("student_id"),
                        rs.getInt("scholarship_id"),
                        rs.getString("student_name"),
                        rs.getString("email"),
                        rs.getString("dept_name") != null ? rs.getString("dept_name") : "",
                        rs.getString("program_name") != null ? rs.getString("program_name") : "",
                        rs.getString("scholarship_name"),
                        rs.getString("scholarship_type"),
                        rs.getString("submitted_str"),
                        rs.getBigDecimal("cgpa").toPlainString(),
                        income,
                        displayStatus,
                        rs.getString("applicant_statement") != null ? rs.getString("applicant_statement") : "",
                        "Approved".equalsIgnoreCase(decision) || "Completed".equalsIgnoreCase(workflowStatus),
                        remarks,
                        rs.getString("updated_str"),
                        docs,
                        rs.getBigDecimal("monthly_bills") == null ? "" : rs.getBigDecimal("monthly_bills").toPlainString(),
                        rs.getString("sibling_count"),
                        rs.getInt("total_family_members"),
                        rs.getBoolean("is_orphan"),
                        rs.getString("awards"),
                        rs.getString("skills")
                    );
                    java.sql.Timestamp interviewStart = rs.getTimestamp("interview_starts_at");
                    java.sql.Timestamp interviewEnd = rs.getTimestamp("interview_ends_at");
                    application.setInterviewSchedule(
                        interviewStart == null ? null : interviewStart.toLocalDateTime(),
                        interviewEnd == null ? null : interviewEnd.toLocalDateTime(),
                        rs.getString("meeting_link")
                    );
                    results.add(application);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load applications from MySQL: " + e.getMessage(), e);
        }
        return results;
    }

    private List<Document> loadDocumentsForApplication(Connection conn, int applicationId) throws SQLException {
        List<Document> docs = new ArrayList<>();
        String sql = "SELECT document_id, document_type, file_path FROM documents WHERE application_id = ? ORDER BY document_id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    docs.add(new Document(
                        rs.getInt("document_id"),
                        applicationId,
                        rs.getString("document_type"),
                        rs.getString("file_path"),
                        true,
                        false
                    ));
                }
            }
        }
        return docs;
    }

    public boolean isApplicationOwnedByAnotherStudent(String studentId, int applicationId) {
        String sql = "SELECT student_id FROM applications WHERE application_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String owner = rs.getString("student_id");
                    return owner != null && !owner.equalsIgnoreCase(studentId.trim());
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to verify application ownership: " + e.getMessage(), e);
        }
        return false;
    }

    public List<Feedback> getFeedbackRecords() {
        return queryFeedback(null);
    }

    public List<Feedback> findFeedbackForStudent(String studentId) {
        if (studentId == null || studentId.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return queryFeedback(studentId.trim());
    }

    private List<Feedback> queryFeedback(String studentIdFilter) {
        List<Feedback> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT a.application_id, a.student_id, u_s.name AS student_name, "
          + "       s.name AS scholarship_name, sc.name AS scholarship_type, "
          + "       f.feedback_id, f.user_id AS reviewer_id, u_c.name AS reviewer_name, "
          + "       DATE_FORMAT(f.reviewed_at, '%d/%m/%Y') AS reviewed_str, "
          + "       f.decision, f.reason, "
          + "       (SELECT CONCAT(FORMAT(AVG(sas.awarded_score), 2), ' / 10') "
          + "          FROM interviews i JOIN interview_assessments ia ON ia.interview_id = i.interview_id "
          + "          JOIN interview_assessment_scores sas ON sas.assessment_id = ia.assessment_id "
          + "         WHERE i.application_id = a.application_id) AS interview_score "
          + "FROM applications a "
          + "INNER JOIN student_profiles sp ON a.student_id = sp.student_id "
          + "INNER JOIN users u_s ON sp.user_id = u_s.user_id "
          + "INNER JOIN scholarships s ON a.scholarship_id = s.scholarship_id "
          + "INNER JOIN scholarship_categories sc ON sc.category_id = s.category_id "
          + "LEFT JOIN feedback f ON f.application_id = a.application_id "
          + "  AND f.feedback_id = (SELECT MAX(f2.feedback_id) FROM feedback f2 WHERE f2.application_id = a.application_id) "
          + "LEFT JOIN users u_c ON f.user_id = u_c.user_id "
        );
        if (studentIdFilter != null) {
            sql.append("WHERE a.student_id = ? ");
        }
        sql.append("ORDER BY a.application_id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (studentIdFilter != null) {
                ps.setString(1, studentIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int feedbackId = rs.getInt("feedback_id");
                    boolean hasFeedback = !rs.wasNull() && feedbackId > 0;
                    String decision = hasFeedback ? rs.getString("decision") : "Pending Result";
                    String reviewedDate = hasFeedback && rs.getString("reviewed_str") != null ? rs.getString("reviewed_str") : "";
                    String writer = hasFeedback && rs.getString("reviewer_name") != null ? rs.getString("reviewer_name") : "";
                    String reason = hasFeedback && rs.getString("reason") != null ? rs.getString("reason") : "";
                    reason = reason.replaceFirst("^\\[Feedback request [0-9]+\\] ", "");
                    String interviewScore = rs.getString("interview_score");
                    if (interviewScore == null) interviewScore = "Pending Interview";

                    list.add(new Feedback(
                        hasFeedback ? feedbackId : 0,
                        rs.getInt("application_id"),
                        hasFeedback ? rs.getInt("reviewer_id") : 1,
                        rs.getString("student_id"),
                        rs.getString("student_name"),
                        rs.getString("scholarship_name"),
                        rs.getString("scholarship_type"),
                        decision,
                        interviewScore,
                        reviewedDate,
                        writer,
                        hasFeedback,
                        hasFeedback ? "Application reviewed by Scholarship Committee." : "",
                        reason
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load feedback from MySQL: " + e.getMessage(), e);
        }
        return list;
    }

    private String mapDisplayStatus(String workflowStatus, String decision) {
        if (decision != null && !decision.trim().isEmpty()) {
            if ("Approved".equalsIgnoreCase(decision)) return "Selected";
            if ("Not Approved".equalsIgnoreCase(decision) || "Rejected".equalsIgnoreCase(decision)) return "Rejected";
            if ("Incomplete".equalsIgnoreCase(decision)) return "Incomplete";
            if ("Needs Correction".equalsIgnoreCase(decision)) return "Needs Correction";
            if ("Needs Clarification".equalsIgnoreCase(decision)) return "Needs Clarification";
        }
        if ("Under Review".equalsIgnoreCase(workflowStatus)) return "Verified";
        if ("Needs Correction".equalsIgnoreCase(workflowStatus)) return "Needs Correction";
        if ("Completed".equalsIgnoreCase(workflowStatus)) return "Verified";
        return "Pending";
    }

    private BigDecimal parseCurrencyAmount(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String digits = text.replaceAll("[^0-9.]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

