package vanier.conference_management_system;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.ResourceBundle;

/** Provides the current locale and translated application messages. */
public final class I18n {
    private static final String BUNDLE_NAME = "vanier.conference_management_system.i18n.messages";

    private static Locale locale = Locale.CANADA;
    private static ResourceBundle bundle = ResourceBundle.getBundle(BUNDLE_NAME, locale);

    private I18n() {}

    public static Locale getLocale() {
        return locale;
    }

    public static void setLocale(Locale newLocale) {
        locale = newLocale;
        bundle = ResourceBundle.getBundle(BUNDLE_NAME, locale);
    }

    public static ResourceBundle getBundle() {
        return bundle;
    }

    public static String get(String key, Object... values) {
        String text = bundle.getString(key);
        return values.length == 0 ? text : MessageFormat.format(text, values);
    }

    public static String formatDate(LocalDate date) {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(date);
    }

    public static String formatNumber(long number) {
        return NumberFormat.getInstance(locale).format(number);
    }
}