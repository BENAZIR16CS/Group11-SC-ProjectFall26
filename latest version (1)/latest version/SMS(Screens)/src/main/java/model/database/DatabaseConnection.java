package model.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the local SMS database. */
public final class DatabaseConnection {
    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/sms_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    // Local development account created for this workspace; env/system properties override it.
    private static final String DEFAULT_USER = "sms_db";
    private static final String DEFAULT_PASSWORD = "SmsLocalDemo2026";

    private DatabaseConnection() { }

    public static Connection getConnection() throws SQLException {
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

    /** Alias used by repository code; close returned connections with try-with-resources. */
    public static Connection open() throws SQLException { return getConnection(); }

    private static String setting(String environmentName, String propertyName, String fallback) {
        String value = System.getProperty(propertyName);
        if (value == null || value.trim().isEmpty()) value = System.getenv(environmentName);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
