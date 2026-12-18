package cloud9.bookcloud.web;

import cloud9.bookcloud.book.Book;

import org.springframework.stereotype.Component;

/**
 * Cover artwork for a book. Books with an ISBN get the Open Library cover (no API key needed);
 * every book also gets a deterministic "tone" for the typographic cover shown when no image
 * exists or it fails to load. Exposed to templates as {@code @covers}.
 */
@Component("covers")
public class CoverImages {

    static final int TONES = 8;
    private static final String OPEN_LIBRARY = "https://covers.openlibrary.org/b/isbn/%s-%s.jpg?default=false";

    /** Medium-size cover URL, or {@code null} when the book has no ISBN. */
    public String url(Book book) {
        return url(book, "M");
    }

    /** Large cover URL for the detail page, or {@code null} when the book has no ISBN. */
    public String largeUrl(Book book) {
        return url(book, "L");
    }

    /** Stable palette index derived from the title, so a book keeps its colour across pages. */
    public int tone(Book book) {
        String key = book.getTitle() == null ? "" : book.getTitle();
        return Math.floorMod(key.hashCode(), TONES);
    }

    private static String url(Book book, String size) {
        return book.getIsbn() == null ? null : OPEN_LIBRARY.formatted(book.getIsbn(), size);
    }
}
