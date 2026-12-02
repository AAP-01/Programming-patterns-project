package vanier.conference_management_system.service;

import vanier.conference_management_system.dao.CredentialDao;
import vanier.conference_management_system.dao.UserDao;
import vanier.conference_management_system.model.Role;
import vanier.conference_management_system.model.User;

import java.util.Locale;
import java.util.regex.Pattern;

/** Handles participant account creation and role-aware sign-in. */
public class AuthenticationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserDao userDao;
    private final CredentialDao credentialDao;
    private final PasswordService passwordService;

    public AuthenticationService() {
        this(new UserDao(), new CredentialDao(), new PasswordService());
    }

    public AuthenticationService(UserDao userDao, CredentialDao credentialDao,
                                 PasswordService passwordService) {
        this.userDao = userDao;
        this.credentialDao = credentialDao;
        this.passwordService = passwordService;
    }

    public User signIn(String email, String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Enter your email and password.");
        }

        User user = userDao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("Email or password is incorrect."));
        String passwordHash = credentialDao.findByUserId(user.getUserId())
                .map(credential -> credential.getPasswordHash())
                .orElseThrow(() -> new IllegalArgumentException("Email or password is incorrect."));
        if (!passwordService.verify(password, passwordHash)) {
            throw new IllegalArgumentException("Email or password is incorrect.");
        }
        return user;
    }

    public User createParticipant(String firstName, String lastName, String email,
                                  int age, String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("Enter your first and last name.");
        }
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (age < 1 || age > 120) {
            throw new IllegalArgumentException("Enter an age between 1 and 120.");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters.");
        }
        if (userDao.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException("An account already uses that email.");
        }

        User user = new User(firstName.trim(), lastName.trim(), normalizedEmail,
                null, null, age, Role.PARTICIPANT);
        return userDao.createWithCredentials(user, normalizedEmail, passwordService.hash(password));
    }
}
