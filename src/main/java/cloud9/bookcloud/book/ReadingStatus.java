package cloud9.bookcloud.book;

import java.util.Arrays;
import java.util.Optional;

/** Where a book sits on the reader's shelf. Persisted by name. */
public enum ReadingStatus {

    WANT_TO_READ("Want to read", "want"),
    READING("Reading", "reading"),
    READ("Read", "read");

    private final String label;
    private final String slug;

    ReadingStatus(String label, String slug) {
        this.label = label;
        this.slug = slug;
    }

    public String getLabel() {
        return label;
    }

    /** Short, URL- and CSS-friendly identifier (e.g. {@code ?status=reading}). */
    public String getSlug() {
        return slug;
    }

    /** Lenient lookup for user-controlled query strings: accepts the slug or the enum name. */
    public static Optional<ReadingStatus> fromParam(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(s -> s.slug.equalsIgnoreCase(normalized) || s.name().equalsIgnoreCase(normalized))
                .findFirst();
    }
}
