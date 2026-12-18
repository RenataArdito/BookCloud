package cloud9.bookcloud.book;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class BookNotFoundException extends RuntimeException {

    private final long bookId;

    public BookNotFoundException(long bookId) {
        super("No book with id " + bookId);
        this.bookId = bookId;
    }

    public long getBookId() {
        return bookId;
    }
}
