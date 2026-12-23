package model.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a connection to the local SMS database in XAMPP. */
public final class DatabaseConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/sms_db";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // XAMPP default; change if you set a root password.

    private DatabaseConnection() { }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Add MySQL Connector/J to the project libraries.", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
