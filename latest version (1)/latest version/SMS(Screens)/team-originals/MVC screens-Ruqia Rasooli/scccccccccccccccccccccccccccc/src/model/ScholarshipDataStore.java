package model;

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

// Data Tier / Repository (JDBC + XAMPP MySQL, Version 2.0 Normalized Schema)
// Connects the 3 screens (Submit Application, Track Application, View Feedback)
// to the 11 normalized tables defined in schema.sql.
public class ScholarshipDataStore {

    private static ScholarshipDataStore instance;

    // Team decision in Version 2.0: eligibility rules remain in application code
    private static class EligibilityRule {
        final String program;
        final double minCgpa;
        final String details;

        EligibilityRule(String program, double minCgpa, String details) {
            this.program = program;
            this.minCgpa = minCgpa;
            this.details = details;
        }
    }

    private static final Map<Integer, EligibilityRule> ELIGIBILITY_RULES = new HashMap<>();
    static {
        ELIGIBILITY_RULES.put(1001, new EligibilityRule(
            "BS", 2.50,
            "Eligibility: Enrolled in BS program with demonstrated financial need (Min CGPA 2.50).\n"
          + "Required Documents (PDF/DOCX): Marksheets/Degree, Utility Bills, Student ID Card, Father/Guardian Income Slip."
        ));
        ELIGIBILITY_RULES.put(1002, new EligibilityRule(
            "BS", 3.70,
            "Eligibility: Enrolled in BS program with top semester CGPA (>= 3.70).\n"
          + "Required Documents (PDF/DOCX): Latest Academic Transcript/Marksheet, Student ID Card."
        ));
        ELIGIBILITY_RULES.put(1003, new EligibilityRule(
            "MS", 2.75,
            "Eligibility: Enrolled in MS program with financial need (Min CGPA 2.75).\n"
          + "Required Documents (PDF/DOCX): BS Degree & Transcript, Utility Bills, ID Card, Family Income Slip."
        ));
        ELIGIBILITY_RULES.put(1004, new EligibilityRule(
            "PhD", 3.75,
            "Eligibility: Enrolled in PhD program with strong research record and CGPA >= 3.75.\n"
          + "Required Documents (PDF/DOCX): MPhil/MS Transcripts, Student ID Card, Research Synopsis."
        ));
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
        String sql = "SELECT COALESCE(MAX(application_id), 5000) + 1 AS next_id FROM applications";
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

    public List<Scholarship> getAdvertisedScholarships() {
        List<Scholarship> list = new ArrayList<>();
        String sql =
            "SELECT s.scholarship_id, s.name, s.scholarship_type, s.amount, "
          + "       DATE_FORMAT(a.start_date, '%d/%m/%Y') AS start_str, "
          + "       DATE_FORMAT(a.end_date, '%d/%m/%Y') AS end_str "
          + "FROM scholarships s "
          + "INNER JOIN advertisements a ON s.scholarship_id = a.scholarship_id "
          + "ORDER BY s.scholarship_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("scholarship_id");
                String name = rs.getString("name");
                String type = rs.getString("scholarship_type");
                BigDecimal amount = rs.getBigDecimal("amount");
                String startDate = rs.getString("start_str");
                String endDate = rs.getString("end_str");

                EligibilityRule rule = ELIGIBILITY_RULES.getOrDefault(
                    id,
                    new EligibilityRule("BS", 2.50, "Award Amount: PKR " + (amount != null ? amount.toPlainString() : "0"))
                );
                String details = rule.details + "\nAward Amount: PKR " + (amount != null ? amount.toPlainString() : "0");

                list.add(new Scholarship(
                    id, name, type, rule.program, startDate, endDate, "Advertised", rule.minCgpa, details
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

    public void addApplication(Application app) {
        if (app == null) return;

        String insertAppSql =
            "INSERT INTO applications "
          + "(student_id, scholarship_id, status, cgpa, family_income, monthly_bills, sibling_count, is_orphan) "
          + "VALUES (?, ?, 'Submitted', ?, ?, NULL, NULL, FALSE)";

        String insertDocSql =
            "INSERT INTO documents (application_id, document_type, file_path) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int generatedAppId;
                try (PreparedStatement ps = conn.prepareStatement(insertAppSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, app.getStudentId());
                    ps.setInt(2, app.getScholarshipId());
                    ps.setBigDecimal(3, new BigDecimal(app.getCgpa()));

                    BigDecimal income = parseCurrencyAmount(app.getFamilyIncome());
                    if (income != null) {
                        ps.setBigDecimal(4, income);
                    } else {
                        ps.setNull(4, Types.DECIMAL);
                    }

                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated application_id.");
                        }
                        generatedAppId = keys.getInt(1);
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
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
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
          + "       s.name AS scholarship_name, s.scholarship_type, "
          + "       DATE_FORMAT(a.submission_date, '%d/%m/%Y') AS submitted_str, "
          + "       a.cgpa, a.family_income, a.status, "
          + "       f.decision AS feedback_decision, f.reason AS feedback_reason, "
          + "       DATE_FORMAT(COALESCE(f.reviewed_at, a.submission_date), '%d/%m/%Y') AS updated_str "
          + "FROM applications a "
          + "INNER JOIN student_profiles sp ON a.student_id = sp.student_id "
          + "INNER JOIN users u ON sp.user_id = u.user_id "
          + "LEFT JOIN programs p ON sp.program_id = p.program_id "
          + "LEFT JOIN departments d ON p.dept_id = d.dept_id "
          + "INNER JOIN scholarships s ON a.scholarship_id = s.scholarship_id "
          + "LEFT JOIN feedback f ON a.application_id = f.application_id "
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

                    results.add(new Application(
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
                        "",
                        "Approved".equalsIgnoreCase(decision) || "Completed".equalsIgnoreCase(workflowStatus),
                        remarks,
                        rs.getString("updated_str"),
                        docs
                    ));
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
          + "       s.name AS scholarship_name, s.scholarship_type, "
          + "       f.feedback_id, f.user_id AS reviewer_id, u_c.name AS reviewer_name, "
          + "       DATE_FORMAT(f.reviewed_at, '%d/%m/%Y') AS reviewed_str, "
          + "       f.decision, f.reason "
          + "FROM applications a "
          + "INNER JOIN student_profiles sp ON a.student_id = sp.student_id "
          + "INNER JOIN users u_s ON sp.user_id = u_s.user_id "
          + "INNER JOIN scholarships s ON a.scholarship_id = s.scholarship_id "
          + "LEFT JOIN feedback f ON a.application_id = f.application_id "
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

                    list.add(new Feedback(
                        hasFeedback ? feedbackId : 0,
                        rs.getInt("application_id"),
                        hasFeedback ? rs.getInt("reviewer_id") : 1,
                        rs.getString("student_id"),
                        rs.getString("student_name"),
                        rs.getString("scholarship_name"),
                        rs.getString("scholarship_type"),
                        decision,
                        hasFeedback ? "Reviewed" : "Pending Interview",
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
            if ("Approved".equalsIgnoreCase(decision)) return "Approved";
            if ("Not Approved".equalsIgnoreCase(decision) || "Rejected".equalsIgnoreCase(decision)) return "Rejected";
            if ("Incomplete".equalsIgnoreCase(decision)) return "Incomplete";
            if ("Needs Clarification".equalsIgnoreCase(decision)) return "Needs Clarification";
        }
        if ("Under Review".equalsIgnoreCase(workflowStatus)) return "Verified";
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
