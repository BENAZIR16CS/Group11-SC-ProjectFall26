package model.repository.committee;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import model.database.DatabaseConnection;

/** Small command-line check that confirms Java can reach the selected SMS database. */
public final class DatabaseSetupCheck {
    private DatabaseSetupCheck() { }

    public static void main(String[] args) {
        // try-with-resources closes the connection even when the query reports an error.
        try (Connection connection = DatabaseConnection.open()) {
            DatabaseMetaData metadata = connection.getMetaData();
            System.out.println("Connected to " + connection.getCatalog());
            System.out.println("Database server: " + metadata.getDatabaseProductName()
                    + " " + metadata.getDatabaseProductVersion());

            try (ResultSet tables = metadata.getTables(connection.getCatalog(), null, "%", new String[]{"TABLE"})) {
                System.out.println("Tables:");
                while (tables.next()) System.out.println(" - " + tables.getString("TABLE_NAME"));
            }
        } catch (SQLException error) {
            System.err.println("Database connection failed: " + error.getMessage());
            System.err.println("Check that MySQL is running, the schema is imported, and JDBC settings are correct.");
            System.exit(1);
        }
    }
}
