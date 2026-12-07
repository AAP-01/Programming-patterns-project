package vanier.conference_management_system.service;

import vanier.conference_management_system.I18n;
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
            throw new IllegalArgumentException(I18n.get("auth.credentialsRequired"));
        }

        User user = userDao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("auth.invalidCredentials")));
        String passwordHash = credentialDao.findByUserId(user.getUserId())
                .map(credential -> credential.getPasswordHash())
                .orElseThrow(() -> new IllegalArgumentException(I18n.get("auth.invalidCredentials")));
        if (!passwordService.verify(password, passwordHash)) {
            throw new IllegalArgumentException(I18n.get("auth.invalidCredentials"));
        }
        return user;
    }

    public User createParticipant(String firstName, String lastName, String email,
                                  int age, String password) {
        String normalizedEmail = normalizeEmail(email);
        validateProfile(firstName, lastName, normalizedEmail, age);
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(I18n.get("signup.passwordLength"));
        }
        if (userDao.findByEmail(normalizedEmail).isPresent()) {
            throw new IllegalArgumentException(I18n.get("signup.emailTaken"));
        }

        User user = new User(firstName.trim(), lastName.trim(), normalizedEmail,
                null, null, age, Role.PARTICIPANT);
        return userDao.createWithCredentials(user, normalizedEmail, passwordService.hash(password));
    }

    /**
     * Updates the signed-in user's own profile. The same rules as sign-up apply, and the new
     * email must not belong to another account. Role, phone and organization are kept.
     */
    public User updateProfile(User actor, String firstName, String lastName, String email, int age) {
        if (actor == null) {
            throw new IllegalStateException(I18n.get("auth.signInRequired"));
        }
        String normalizedEmail = normalizeEmail(email);
        validateProfile(firstName, lastName, normalizedEmail, age);
        boolean emailTakenByOther = userDao.findByEmail(normalizedEmail)
                .map(existing -> existing.getUserId() != actor.getUserId())
                .orElse(false);
        if (emailTakenByOther) {
            throw new IllegalArgumentException(I18n.get("signup.emailTaken"));
        }

        User stored = userDao.findById(actor.getUserId())
                .orElseThrow(() -> new IllegalStateException(I18n.get("registration.accountMissing")));
        stored.setFirstName(firstName.trim());
        stored.setLastName(lastName.trim());
        stored.setEmail(normalizedEmail);
        stored.setAge(age);
        userDao.update(stored);
        return stored;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateProfile(String firstName, String lastName, String normalizedEmail, int age) {
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException(I18n.get("signup.namesRequired"));
        }
        if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException(I18n.get("signup.validEmail"));
        }
        if (age < 1 || age > 120) {
            throw new IllegalArgumentException(I18n.get("signup.invalidAge"));
        }
    }
}
