package vanier.conference_management_system.database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;
import vanier.conference_management_system.service.PasswordService;


/** Creates SQLite connections and initializes or upgrades the local database. */
public final class Database {

    private static final Logger LOGGER = Logger.getLogger(Database.class.getName());

    private static final String DEFAULT_URL = "jdbc:sqlite:conference.db";

    private static String url = DEFAULT_URL;

    private Database() {

    }

    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    public static void setUrl(String newUrl) {
        url = newUrl;
    }

    public static void resetUrl() {
        url = DEFAULT_URL;
    }

    public static void createTables() {
        runScript("database/schema.sql");
        migrateSchema();
    }

    public static void insertSeedData() {
        if (countUsers() == 0) {
            runScript("database/seed.sql");
        }
    }

    public static void initialize() {
        createTables();
        insertSeedData();
    }

    private static void migrateSchema() {
        try (Connection connection = getConnection()) {
            addColumnIfMissing(connection, "users", "age",
                    "INTEGER NOT NULL DEFAULT 18 CHECK (age > 0)");
            addColumnIfMissing(connection, "conferences", "start_time",
                    "TEXT NOT NULL DEFAULT '09:00'");
            addColumnIfMissing(connection, "conferences", "end_time",
                    "TEXT NOT NULL DEFAULT '17:00'");

            if (!hasColumn(connection, "credentials", "password_hash")
                    && hasColumn(connection, "credentials", "password")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE credentials RENAME COLUMN password TO password_hash");
                }
            }
            hashLegacyPasswords(connection);
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_registrations_waiting_position "
                        + "ON registrations (conference_id, waiting_position)");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not update the database schema", e);
            throw new DataAccessException("Could not update the database schema", e);
        }
    }

    private static void hashLegacyPasswords(Connection connection) throws SQLException {
        PasswordService passwordService = new PasswordService();
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT user_id, password_hash FROM credentials");
             ResultSet rs = select.executeQuery();
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE credentials SET password_hash = ? WHERE user_id = ?")) {
            while (rs.next()) {
                String storedPassword = rs.getString("password_hash");
                if (storedPassword != null && !storedPassword.startsWith("pbkdf2_sha256$")) {
                    update.setString(1, passwordService.hash(storedPassword));
                    update.setInt(2, rs.getInt("user_id"));
                    update.executeUpdate();
                }
            }
        }
    }

    private static void addColumnIfMissing(Connection connection, String table, String column,
                                           String definition) throws SQLException {
        if (!hasColumn(connection, table, column)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }

    private static boolean hasColumn(Connection connection, String table, String column)
            throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
            return false;
        }
    }

    private static int countUsers() {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not check whether the database has been seeded", e);
            throw new DataAccessException("Could not check database seed data", e);
        }
    }

    private static void runScript(String resourcePath) {
        String sql;
        try (InputStream in = Database.class.getResourceAsStream("/vanier/conference_management_system/" + resourcePath)) {
            if (in == null) {
                throw new DataAccessException("SQL file not found: " + resourcePath);
            }
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Could not read " + resourcePath, e);
            throw new DataAccessException("Could not read " + resourcePath, e);
        }

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String command : removeComments(sql).split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Could not run " + resourcePath, e);
            throw new DataAccessException("Could not run " + resourcePath, e);
        }
    }

    private static String removeComments(String sql) {
        StringBuilder result = new StringBuilder();
        for (String line : sql.split("\n")) {
            int commentStart = line.indexOf("--");
            result.append(commentStart >= 0 ? line.substring(0, commentStart) : line).append("\n");
        }
        return result.toString();
    }
}