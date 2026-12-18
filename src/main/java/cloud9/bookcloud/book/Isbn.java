package cloud9.bookcloud.book;

import java.util.Locale;

/**
 * ISBN helpers. ISBNs are stored in a canonical form (digits plus an optional trailing {@code X},
 * no hyphens or spaces) so that "978-0-14-143951-8" and "9780141439518" are the same book.
 */
public final class Isbn {

    private Isbn() {
    }

    /** Returns the canonical form, or {@code null} for blank input. Does not validate the checksum. */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String compact = raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        return compact.isEmpty() ? null : compact;
    }

    /**
     * The storage form: a valid ISBN-10 is converted to its ISBN-13 equivalent, so one edition is
     * recognised whichever form was typed. Anything else is returned normalised but unchanged.
     */
    public static String canonical(String raw) {
        String isbn = normalize(raw);
        if (isbn != null && isbn.length() == 10 && isValidIsbn10(isbn)) {
            return toIsbn13(isbn);
        }
        return isbn;
    }

    static String toIsbn13(String isbn10) {
        String body = "978" + isbn10.substring(0, 9);
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = body.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        return body + ((10 - sum % 10) % 10);
    }

    /** True for a well-formed ISBN-10 or ISBN-13 with a correct check digit. */
    public static boolean isValid(String raw) {
        String isbn = normalize(raw);
        if (isbn == null) {
            return false;
        }
        return switch (isbn.length()) {
            case 10 -> isValidIsbn10(isbn);
            case 13 -> isValidIsbn13(isbn);
            default -> false;
        };
    }

    private static boolean isValidIsbn10(String isbn) {
        if (!isbn.matches("\\d{9}[\\dX]")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = isbn.charAt(i);
            int value = (c == 'X') ? 10 : c - '0';
            sum += value * (10 - i);
        }
        return sum % 11 == 0;
    }

    private static boolean isValidIsbn13(String isbn) {
        if (!isbn.matches("\\d{13}")) {
            return false;
        }
        int sum = 0;
        for (int i = 0; i < 13; i++) {
            int digit = isbn.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        return sum % 10 == 0;
    }
}
