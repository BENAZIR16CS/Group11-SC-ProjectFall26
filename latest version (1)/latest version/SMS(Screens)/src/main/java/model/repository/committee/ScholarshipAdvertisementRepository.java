package model.repository.committee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import model.database.DatabaseConnection;
import model.domain.committee.ScholarshipAdvertisementDomain;

/** Saves and loads advertisement data using the normalized scholarship tables. */
public final class ScholarshipAdvertisementRepository {

    /** Reads the table rows and joins the degree-level name for the screen. */
    public List<ScholarshipAdvertisementDomain> findAll() throws SQLException {
        String sql = "SELECT a.advertisement_id, s.name, sc.name AS category_name, "
                + "COALESCE(pl.name, 'Not specified') AS program_level, "
                + "s.details, a.poster_path, a.opens_at, a.deadline_at "
                + "FROM advertisements a JOIN scholarships s ON s.scholarship_id = a.scholarship_id "
                + "JOIN scholarship_categories sc ON sc.category_id = s.category_id "
                + "LEFT JOIN program_levels pl ON pl.program_level_id = s.eligible_program_level_id "
                + "ORDER BY a.advertisement_id DESC";
        List<ScholarshipAdvertisementDomain> advertisements = new ArrayList<>();
        try (Connection connection = DatabaseConnection.open();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                ScholarshipAdvertisementDomain item = new ScholarshipAdvertisementDomain(
                        rows.getString("name"), rows.getString("category_name"),
                        rows.getString("program_level"), rows.getString("details"),
                        rows.getString("poster_path"), rows.getTimestamp("opens_at").toLocalDateTime(),
                        rows.getTimestamp("deadline_at").toLocalDateTime());
                item.setAdvertisementId(formatId(rows.getInt("advertisement_id")));
                item.setActive(item.getApplicationDeadline().isAfter(java.time.LocalDateTime.now()));
                advertisements.add(item);
            }
        }
        return advertisements;
    }

    /** Inserts a scholarship and its advertisement together, or updates both together. */
    public void save(ScholarshipAdvertisementDomain item, String advertisementId, int committeeUserId) throws SQLException {
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                int categoryId = findCategoryId(connection, item.getCategory());
                int levelId = findProgramLevelId(connection, item.getEligibleProgram());
                if (categoryId == 0) throw new SQLException("The selected category is missing from scholarship_categories.");
                if (levelId == 0) throw new SQLException("The selected degree level is missing from program_levels.");
                if (advertisementId == null || advertisementId.isEmpty()) {
                    insertNew(connection, item, categoryId, levelId, committeeUserId);
                } else {
                    updateExisting(connection, item, categoryId, levelId, parseId(advertisementId));
                }
                connection.commit();
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    /** Removes the student-visible advertisement while preserving scholarships with application history. */
    public boolean removeAdvertisement(String advertisementId) throws SQLException {
        int id = parseId(advertisementId);
        try (Connection connection = DatabaseConnection.open()) {
            connection.setAutoCommit(false);
            try {
                int scholarshipId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT scholarship_id FROM advertisements WHERE advertisement_id = ? FOR UPDATE")) {
                    statement.setInt(1, id);
                    try (ResultSet rows = statement.executeQuery()) {
                        if (!rows.next()) throw new SQLException("The selected advertisement no longer exists.");
                        scholarshipId = rows.getInt("scholarship_id");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM advertisements WHERE advertisement_id = ?")) {
                    statement.setInt(1, id);
                    if (statement.executeUpdate() != 1) throw new SQLException("Could not remove the selected advertisement.");
                }

                boolean hasApplications;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT 1 FROM applications WHERE scholarship_id = ? LIMIT 1")) {
                    statement.setInt(1, scholarshipId);
                    try (ResultSet rows = statement.executeQuery()) { hasApplications = rows.next(); }
                }
                if (!hasApplications) {
                    try (PreparedStatement statement = connection.prepareStatement(
                            "DELETE FROM scholarships WHERE scholarship_id = ?")) {
                        statement.setInt(1, scholarshipId);
                        statement.executeUpdate();
                    }
                }
                connection.commit();
                return hasApplications;
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /** Adds both related records so an incomplete advertisement cannot be left behind. */
    private void insertNew(Connection connection, ScholarshipAdvertisementDomain item, int categoryId, int levelId, int committeeUserId)
            throws SQLException {
        String scholarshipSql = "INSERT INTO scholarships "
                + "(name, category_id, amount, eligible_program_level_id, details) VALUES (?, ?, NULL, ?, ?)";
        int scholarshipId;
        try (PreparedStatement statement = connection.prepareStatement(scholarshipSql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, item.getTitle());
            statement.setInt(2, categoryId);
            statement.setInt(3, levelId);
            statement.setString(4, item.getDetails());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Database did not return the new scholarship ID.");
                scholarshipId = keys.getInt(1);
            }
        }
        String advertisementSql = "INSERT INTO advertisements "
                + "(scholarship_id, user_id, poster_path, opens_at, deadline_at) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(advertisementSql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, scholarshipId);
            if (committeeUserId > 0) statement.setInt(2, committeeUserId);
            else statement.setNull(2, java.sql.Types.INTEGER);
            statement.setString(3, item.getPosterPath());
            statement.setTimestamp(4, Timestamp.valueOf(item.getApplicationOpens()));
            statement.setTimestamp(5, Timestamp.valueOf(item.getApplicationDeadline()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) item.setAdvertisementId(formatId(keys.getInt(1)));
            }
        }
    }

    /** Updates the selected advertisement and its scholarship fields in one transaction. */
    private void updateExisting(Connection connection, ScholarshipAdvertisementDomain item,
            int categoryId, int levelId, int advertisementId) throws SQLException {
        int scholarshipId;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT scholarship_id FROM advertisements WHERE advertisement_id = ?")) {
            statement.setInt(1, advertisementId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) throw new SQLException("The selected advertisement no longer exists.");
                scholarshipId = rows.getInt(1);
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE scholarships SET name = ?, category_id = ?, eligible_program_level_id = ?, details = ? WHERE scholarship_id = ?")) {
            statement.setString(1, item.getTitle());
            statement.setInt(2, categoryId);
            statement.setInt(3, levelId);
            statement.setString(4, item.getDetails());
            statement.setInt(5, scholarshipId);
            statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE advertisements SET poster_path = ?, opens_at = ?, deadline_at = ? WHERE advertisement_id = ?")) {
            statement.setString(1, item.getPosterPath());
            statement.setTimestamp(2, Timestamp.valueOf(item.getApplicationOpens()));
            statement.setTimestamp(3, Timestamp.valueOf(item.getApplicationDeadline()));
            statement.setInt(4, advertisementId);
            if (statement.executeUpdate() != 1) throw new SQLException("Could not update the selected advertisement.");
        }
    }

    private int findProgramLevelId(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT program_level_id FROM program_levels WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) { return rows.next() ? rows.getInt(1) : 0; }
        }
    }

    private int findCategoryId(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT category_id FROM scholarship_categories WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) { return rows.next() ? rows.getInt(1) : 0; }
        }
    }

    private String formatId(int id) { return String.format(java.util.Locale.ROOT, "SCH-%03d", id); }
    private int parseId(String value) throws SQLException {
        try { return Integer.parseInt(value.replaceFirst("^SCH-", "")); }
        catch (NumberFormatException error) { throw new SQLException("Invalid advertisement ID.", error); }
    }
}
