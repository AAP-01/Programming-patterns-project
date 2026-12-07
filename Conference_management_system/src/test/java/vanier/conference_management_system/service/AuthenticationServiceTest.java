package vanier.conference_management_system.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vanier.conference_management_system.I18n;
import vanier.conference_management_system.dao.CredentialDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.database.Database;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationServiceTest {

    @TempDir
    Path tempDir;

    private AuthenticationService authenticationService;
    private CredentialDao credentialDao;
    private UserDao userDao;

    @BeforeEach
    void setUp() {
        Database.setUrl("jdbc:sqlite:" + tempDir.resolve("authentication-test.db"));
        Database.initialize();
        userDao = new UserDao();
        credentialDao = new CredentialDao();
        authenticationService = new AuthenticationService(userDao, credentialDao, new PasswordService());
    }

    @AfterEach
    void tearDown() {
        Database.resetUrl();
        I18n.setLocale(Locale.ENGLISH);
    }

    @Test
    void signsInSeededAdministratorWithPassword() {
        User user = authenticationService.signIn("admin@conference.local", "admin123");

        assertEquals(Role.ADMIN, user.getRole());
    }

    @Test
    void rejectsIncorrectPassword() {
        assertThrows(IllegalArgumentException.class,
                () -> authenticationService.signIn("admin@conference.local", "wrong-password"));
    }

    @Test
    void validationMessageUsesSelectedLanguage() {
        I18n.setLocale(Locale.FRENCH);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> authenticationService.signIn("", ""));

        assertEquals("Entrez votre courriel et votre mot de passe.", error.getMessage());
    }

    @Test
    void createsParticipantWithHashedPasswordAndAge() {
        User created = authenticationService.createParticipant(
                "Test", "Participant", "test@example.com", 24, "password123");

        User stored = userDao.findById(created.getUserId()).orElseThrow();
        String storedHash = credentialDao.findByUserId(created.getUserId()).orElseThrow().getPasswordHash();
        assertEquals(24, stored.getAge());
        assertNotEquals("password123", storedHash);
        assertTrue(new PasswordService().verify("password123", storedHash));
    }

    @Test
    void rejectsDuplicateEmail() {
        assertThrows(IllegalArgumentException.class, () -> authenticationService.createParticipant(
                "Another", "User", "CREDO.DOTSE@example.com", 20, "password123"));
    }

    @Test
    void participantCanUpdateOwnProfile() {
        User credo = userDao.findByEmail("credo.dotse@example.com").orElseThrow();

        authenticationService.updateProfile(credo, "Kodjo", "Dotse", "KODJO@example.com", 23);

        User stored = userDao.findById(credo.getUserId()).orElseThrow();
        assertEquals("Kodjo", stored.getFirstName());
        assertEquals("kodjo@example.com", stored.getEmail());
        assertEquals(23, stored.getAge());
        assertEquals(Role.PARTICIPANT, stored.getRole());
        assertEquals(credo.getUserId(), authenticationService.signIn("kodjo@example.com", "demoPassword1").getUserId());
    }

    @Test
    void profileUpdateRejectsAnotherUsersEmailAndInvalidAge() {
        User credo = userDao.findByEmail("credo.dotse@example.com").orElseThrow();

        assertThrows(IllegalArgumentException.class, () -> authenticationService.updateProfile(
                credo, "Credo", "Dotse", "john.castroverde@example.com", 22));
        assertThrows(IllegalArgumentException.class, () -> authenticationService.updateProfile(
                credo, "Credo", "Dotse", "credo.dotse@example.com", 0));
        assertDoesNotThrow(() -> authenticationService.updateProfile(
                credo, "Credo", "Dotse", "credo.dotse@example.com", 22));
    }

    @Test
    void upgradesOlderDatabaseSchemaAndPlaintextPassword() throws Exception {
        String legacyUrl = "jdbc:sqlite:" + tempDir.resolve("legacy-test.db");
        Database.setUrl(legacyUrl);
        try (Connection connection = DriverManager.getConnection(legacyUrl);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE users (user_id INTEGER PRIMARY KEY, first_name TEXT NOT NULL, "
                    + "last_name TEXT NOT NULL, email TEXT NOT NULL UNIQUE, phone TEXT, organization TEXT, "
                    + "role TEXT NOT NULL, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("CREATE TABLE credentials (user_id INTEGER PRIMARY KEY, username TEXT NOT NULL UNIQUE, "
                    + "password TEXT NOT NULL, FOREIGN KEY (user_id) REFERENCES users(user_id))");
            statement.execute("CREATE TABLE conferences (conference_id INTEGER PRIMARY KEY, title TEXT NOT NULL, "
                    + "description TEXT NOT NULL, venue TEXT NOT NULL, start_date TEXT NOT NULL, end_date TEXT NOT NULL, "
                    + "registration_open_date TEXT NOT NULL, registration_close_date TEXT NOT NULL, "
                    + "capacity INTEGER NOT NULL, status TEXT NOT NULL, created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP)");
            statement.execute("INSERT INTO users (user_id, first_name, last_name, email, role) "
                    + "VALUES (1, 'Legacy', 'Admin', 'legacy@example.com', 'ADMIN')");
            statement.execute("INSERT INTO credentials (user_id, username, password) "
                    + "VALUES (1, 'legacy', 'legacy-password')");
        }

        Database.initialize();

        User user = authenticationService.signIn("legacy@example.com", "legacy-password");
        String upgradedHash = credentialDao.findByUserId(user.getUserId()).orElseThrow().getPasswordHash();
        assertEquals(18, userDao.findById(user.getUserId()).orElseThrow().getAge());
        assertNotEquals("legacy-password", upgradedHash);
        assertTrue(new PasswordService().verify("legacy-password", upgradedHash));
    }
}
