package vanier.conference_management_system;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks locale switching and locale-sensitive formatting. */
class I18nTest {

    @AfterEach
    void tearDown() {
        I18n.setLocale(Locale.CANADA);
    }

    @Test
    void switchingLocaleChangesBundleText() {
        I18n.setLocale(Locale.CANADA);
        assertEquals("Profile", I18n.get("profile.title"));

        I18n.setLocale(Locale.CANADA_FRENCH);
        assertEquals("Profil", I18n.get("profile.title"));
        assertEquals("Capacité : 80", I18n.get("conf.capacity", 80));
    }

    @Test
    void datesAndNumbersFollowTheSelectedLocale() {
        LocalDate date = LocalDate.of(2027, 5, 15);

        I18n.setLocale(Locale.CANADA);
        assertEquals("May 15, 2027", I18n.formatDate(date));
        assertEquals("1,234,567", I18n.formatNumber(1_234_567));

        I18n.setLocale(Locale.CANADA_FRENCH);
        assertEquals("15 mai 2027", I18n.formatDate(date));
        // French Canada groups digits with a (narrow) non-breaking space.
        assertEquals("1 234 567", I18n.formatNumber(1_234_567).replaceAll("[\\s\\u00a0\\u202f]", " "));
    }
}
