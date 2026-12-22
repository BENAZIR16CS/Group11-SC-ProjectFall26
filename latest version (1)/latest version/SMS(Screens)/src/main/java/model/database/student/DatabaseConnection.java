package model.database.student;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// JDBC connection helper for the shared MySQL database.
public class DatabaseConnection {

    private static final String USER = setting("SMS_DB_USER", "sms.db.user", "sms_app");
    private static final String PASSWORD = setting("SMS_DB_PASSWORD", "sms.db.password", "SmsLocalDemo2026");
    private static final String URL = setting("SMS_DB_URL", "sms.db.url",
        "jdbc:mysql://localhost:3306/sms_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "MySQL JDBC Driver not found. Add mysql-connector-j.jar to Referenced Libraries.", e
            );
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    private static String setting(String environmentName, String propertyName, String fallback) {
        String value = System.getProperty(propertyName);
        if (value == null || value.trim().isEmpty()) value = System.getenv(environmentName);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
