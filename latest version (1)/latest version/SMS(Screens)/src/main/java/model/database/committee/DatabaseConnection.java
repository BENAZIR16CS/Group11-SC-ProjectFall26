package model.database.committee;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the shared SMS database using MySQL Connector/J. */
public final class DatabaseConnection {
    // The default matches the shared team database name. Environment values can override it.
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/sms_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "sms_app";
    private static final String DEFAULT_PASSWORD = "SmsLocalDemo2026";

    private DatabaseConnection() { }

    /** Opens one short-lived connection; callers should use try-with-resources to close it. */
    public static Connection open() throws SQLException {
        String url = setting("SMS_DB_URL", "sms.db.url", DEFAULT_URL);
        String user = setting("SMS_DB_USER", "sms.db.user", DEFAULT_USER);
        String password = setting("SMS_DB_PASSWORD", "sms.db.password", DEFAULT_PASSWORD);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Add MySQL Connector/J to the project libraries.", e);
        }
        return DriverManager.getConnection(url, user, password);
    }

    /** Reads a system property first, then an environment variable, then a safe default. */
    private static String setting(String environmentName, String propertyName, String defaultValue) {
        String value = System.getProperty(propertyName);
        if (value == null || value.trim().isEmpty()) value = System.getenv(environmentName);
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }
}
