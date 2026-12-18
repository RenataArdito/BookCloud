package cloud9.bookcloud.book;

/** Raised when an ISBN is already on the shelf; each edition is catalogued once. */
public class DuplicateIsbnException extends RuntimeException {

    public static final String FIELD = "isbn";

    public DuplicateIsbnException(String isbn) {
        super("A book with ISBN " + isbn + " is already on your shelf.");
    }
}
