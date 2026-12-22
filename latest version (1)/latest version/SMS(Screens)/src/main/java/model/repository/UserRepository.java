package model.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.database.DatabaseConnection;
import model.domain.AccountCredentials;

/** Runs database queries for user accounts and role profiles. */
public class UserRepository {
    public AccountCredentials findLoginAccount(String role, String identifier)
        throws SQLException {
        String identifierColumn = UserStore.ROLE_STUDENT.equals(role)
                ? "sp.student_id" : "u.email";
        String sql = "SELECT u.user_id, u.name, u.email, u.role, sp.student_id, "
                + "u.password_salt, u.password_hash "
                + "FROM users u LEFT JOIN student_profiles sp ON sp.user_id = u.user_id "
                + "WHERE " + identifierColumn + " = ? AND u.role = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, identifier.trim());
            statement.setString(2, role);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) return null;
                return new AccountCredentials(
                    result.getInt("user_id"), result.getString("name"),
                    result.getString("email"), result.getString("role"),
                    result.getString("student_id"), result.getString("password_salt"),
                    result.getString("password_hash")
                );
            }
        }
    }

    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email.trim());
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public boolean studentIdExists(String studentId) throws SQLException {
        String sql = "SELECT 1 FROM student_profiles WHERE student_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public String findStudentEmail(String studentId) throws SQLException {
        String sql = "SELECT u.email FROM student_profiles sp "
                + "JOIN users u ON u.user_id = sp.user_id WHERE sp.student_id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("email") : null;
            }
        }
    }

    /** Saves the shared account and its student or committee profile together. */
    public void createAccount(
        String name, String email, String role, String studentId,
        String salt, String passwordHash
    ) throws SQLException {
        String insertUser = "INSERT INTO users (name, email, role, password_salt, password_hash) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int userId;
                try (PreparedStatement statement = connection.prepareStatement(
                        insertUser, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, name.trim());
                    statement.setString(2, email.trim().toLowerCase());
                    statement.setString(3, role);
                    statement.setString(4, salt);
                    statement.setString(5, passwordHash);
                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("The inserted user ID was not returned.");
                        }
                        userId = keys.getInt(1);
                    }
                }

                if (UserStore.ROLE_STUDENT.equals(role)) {
                    String sql = "INSERT INTO student_profiles (student_id, user_id) VALUES (?, ?)";
                    try (PreparedStatement profile = connection.prepareStatement(sql)) {
                        profile.setString(1, studentId);
                        profile.setInt(2, userId);
                        profile.executeUpdate();
                    }
                } else {
                    String sql = "INSERT INTO committee_profiles (user_id) VALUES (?)";
                    try (PreparedStatement profile = connection.prepareStatement(sql)) {
                        profile.setInt(1, userId);
                        profile.executeUpdate();
                    }
                }

                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        }
    }
}
