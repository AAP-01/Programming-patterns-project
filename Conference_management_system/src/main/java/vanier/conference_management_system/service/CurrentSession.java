package vanier.conference_management_system.service;

import vanier.conference_management_system.I18n;
import vanier.conference_management_system.model.User;

import java.util.Optional;

/** Stores the user currently signed in to the desktop application. */
public final class CurrentSession {

    private static User currentUser;

    private CurrentSession() {
    }

    public static void signIn(User user) {
        currentUser = user;
    }

    public static Optional<User> getUser() {
        return Optional.ofNullable(currentUser);
    }

    public static User requireUser() {
        return getUser().orElseThrow(() -> new IllegalStateException(I18n.get("auth.signInRequired")));
    }

    public static void signOut() {
        currentUser = null;
    }
}
