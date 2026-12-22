package model.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.database.DatabaseConnection;

/** Reads the shared lookup values used by both student and committee forms. */
public final class CatalogRepository {
    public List<String> findScholarshipCategories() throws SQLException {
        return readNames("SELECT name FROM scholarship_categories ORDER BY name");
    }

    public List<String> findProgramLevels() throws SQLException {
        return readNames("SELECT name FROM program_levels ORDER BY FIELD(name, 'BS', 'MS', 'MPhil', 'Associate Degree', 'PhD'), name");
    }

    private List<String> readNames(String sql) throws SQLException {
        List<String> values = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) values.add(rows.getString("name"));
        }
        return values;
    }
}
