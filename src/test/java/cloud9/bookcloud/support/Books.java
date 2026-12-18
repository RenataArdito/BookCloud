package cloud9.bookcloud.support;

import cloud9.bookcloud.book.BookInput;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;

/** Test data builder for {@link BookInput}. */
public final class Books {

    private final BookInput input = new BookInput();

    private Books(String title, String author) {
        input.setTitle(title);
        input.setAuthor(author);
        input.setGenre(Genre.FANTASY);
        input.setStatus(ReadingStatus.WANT_TO_READ);
    }

    public static Books book(String title, String author) {
        return new Books(title, author);
    }

    public Books genre(Genre genre) {
        input.setGenre(genre);
        return this;
    }

    public Books status(ReadingStatus status) {
        input.setStatus(status);
        return this;
    }

    public Books isbn(String isbn) {
        input.setIsbn(isbn);
        return this;
    }

    public Books publisher(String publisher) {
        input.setPublisher(publisher);
        return this;
    }

    public Books pages(Integer pages) {
        input.setPages(pages);
        return this;
    }

    public Books rating(Integer rating) {
        input.setRating(rating);
        return this;
    }

    public Books year(Integer year) {
        input.setPublicationYear(year);
        return this;
    }

    public Books notes(String notes) {
        input.setNotes(notes);
        return this;
    }

    public BookInput build() {
        return input;
    }
}
