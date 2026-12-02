import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Shared account storage: Registration saves here and Login checks here. */
public final class UserStore {
    private UserStore() { }

    public static final String ROLE_STUDENT = "Student";
    public static final String ROLE_COMMITTEE = "Committee Member";
    public static final String[] STUDENT_IDS = {
        "2024-CS-101", "2024-CS-102", "2024-CS-103", "2024-CS-104", "2024-CS-105"
    };
    public static final String[] COMMITTEE_EMAILS = {
        "member1@example.com", "member2@example.com", "member3@example.com"
    };

    public static class User {
        public final String name, email, role, studentId, salt, hash;
        User(String name, String email, String role, String studentId, String salt, String hash) {
            this.name = name; this.email = email; this.role = role;
            this.studentId = studentId == null ? "-" : studentId;
            this.salt = salt; this.hash = hash;
        }
    }

    public static User currentUser;

    private static User find(String column, String value) {
        String sql = "SELECT name,email,role,student_id,password_salt,password_hash "
                + "FROM users WHERE " + column + " = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, value.trim());
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) return readUser(r);
            }
        } catch (SQLException e) {
            return null;
        }
        return null;
    }

    private static User readUser(ResultSet r) throws SQLException {
        return new User(r.getString("name"), r.getString("email"), r.getString("role"),
                r.getString("student_id"), r.getString("password_salt"), r.getString("password_hash"));
    }

    public static boolean emailExists(String email) { return find("email", email) != null; }

    public static boolean emailMatchesStudentId(String studentId, String email) {
        if (studentId == null || email == null) return false;
        User u = find("student_id", studentId);
        return u != null && u.email.equalsIgnoreCase(email.trim());
    }

    public static boolean studentIdTaken(String id) {
        return id != null && find("student_id", id) != null;
    }

    public static String canonicalStudentId(String typed) {
        if (typed == null) return null;
        for (String id : STUDENT_IDS) if (id.equalsIgnoreCase(typed.trim())) return id;
        return null;
    }

    public static List<String> availableStudentIds() {
        List<String> free = new ArrayList<>();
        for (String id : STUDENT_IDS) if (!studentIdTaken(id)) free.add(id);
        return free;
    }

    public static boolean isApprovedCommitteeEmail(String email) {
        if (email == null) return false;
        for (String approved : COMMITTEE_EMAILS) if (approved.equalsIgnoreCase(email.trim())) return true;
        return false;
    }

    /** Saves a new registration in the same table Login reads. Null means success. */
    public static String register(String name, String email, String role, String studentId, String password) {
        boolean student = ROLE_STUDENT.equals(role);
        if (student) {
            studentId = canonicalStudentId(studentId);
            if (studentId == null) return "This Student ID is not on the university list.";
            if (studentIdTaken(studentId)) return "This Student ID is already activated. Please log in.";
        } else if (ROLE_COMMITTEE.equals(role)) {
            if (!isApprovedCommitteeEmail(email)) return "This email is not approved for a committee account.";
            studentId = null;
        } else {
            return "Choose a valid account type.";
        }
        if (emailExists(email)) return "This email is already registered. Please log in.";

        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = Base64.getEncoder().encodeToString(saltBytes);
        String sql = "INSERT INTO users (name,email,role,student_id,password_salt,password_hash) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, name.trim());
            p.setString(2, email.trim().toLowerCase());
            p.setString(3, role);
            if (studentId == null) p.setNull(4, Types.VARCHAR); else p.setString(4, studentId);
            p.setString(5, salt);
            p.setString(6, hash(password, saltBytes));
            p.executeUpdate();
            return null;
        } catch (SQLException e) {
            return databaseError(e);
        }
    }

    /** Checks the saved account. Students use ID; committee members use email. */
    public static String login(String role, String identifier, String password) {
        boolean student = ROLE_STUDENT.equals(role);
        User u = find(student ? "student_id" : "email", identifier);
        String failed = (student ? "Incorrect Student ID" : "Incorrect email")
                + " or password. If you have not activated your account yet, use the link below.";
        if (u == null || !u.role.equals(role)) return failed;
        try {
            byte[] entered = Base64.getDecoder().decode(hash(password, Base64.getDecoder().decode(u.salt)));
            byte[] saved = Base64.getDecoder().decode(u.hash);
            if (!MessageDigest.isEqual(entered, saved)) return failed;
        } catch (Exception e) {
            return failed;
        }
        currentUser = u;
        return null;
    }

    private static String databaseError(SQLException e) {
        if (e.getMessage() != null && e.getMessage().contains("Duplicate"))
            return "This email or Student ID is already registered.";
        return "Database connection failed. Check XAMPP, database sms_db, and MySQL Connector/J.";
    }

    private static String hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 65536, 256);
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is not available", e);
        }
    }
}
