package model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// JDBC Connection Helper for XAMPP (MySQL / MariaDB)
// Setup in VS Code:
//   1. Start Apache & MySQL in XAMPP Control Panel.
//   2. Import schema.sql in phpMyAdmin (http://localhost/phpmyadmin).
//   3. Add mysql-connector-j-*.jar to your project's Referenced Libraries (lib/ folder).
public class DatabaseConnection {

    private static final String URL =
        "jdbc:mysql://localhost:3306/scholarship_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // Default XAMPP MySQL password is empty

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
}
