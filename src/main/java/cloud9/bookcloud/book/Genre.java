package cloud9.bookcloud.book;

import java.util.Arrays;
import java.util.Optional;

/** Curated genre list, so filtering and statistics stay consistent. Persisted by name. */
public enum Genre {

    LITERARY_FICTION("Literary fiction"),
    CLASSICS("Classics"),
    ROMANCE("Romance"),
    FANTASY("Fantasy"),
    SCIENCE_FICTION("Science fiction"),
    DYSTOPIAN("Dystopian"),
    MYSTERY("Mystery"),
    THRILLER("Thriller"),
    HORROR("Horror"),
    HISTORICAL_FICTION("Historical fiction"),
    YOUNG_ADULT("Young adult"),
    CHILDRENS("Children's"),
    GRAPHIC_NOVEL("Graphic novel"),
    POETRY("Poetry"),
    BIOGRAPHY("Biography & memoir"),
    NON_FICTION("Non-fiction"),
    SELF_HELP("Self-help"),
    OTHER("Other");

    private final String label;

    Genre(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Lenient lookup for user-controlled query strings. */
    public static Optional<Genre> fromParam(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(g -> g.name().equalsIgnoreCase(normalized))
                .findFirst();
    }
}
