package cloud9.bookcloud.web.api;

import java.time.Instant;
import java.time.LocalDate;

import cloud9.bookcloud.book.Book;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;

/** Public JSON representation of a book; decoupled from the JPA entity. */
public record BookResponse(
        long id,
        String title,
        String author,
        String publisher,
        Genre genre,
        Integer pages,
        Integer publicationYear,
        String isbn,
        ReadingStatus status,
        Integer rating,
        String notes,
        LocalDate finishedOn,
        String coverUrl,
        Instant createdAt,
        Instant updatedAt) {

    static BookResponse of(Book book, String coverUrl) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublisher(),
                book.getGenre(),
                book.getPages(),
                book.getPublicationYear(),
                book.getIsbn(),
                book.getStatus(),
                book.getRating(),
                book.getNotes(),
                book.getFinishedOn(),
                coverUrl,
                book.getCreatedAt(),
                book.getUpdatedAt());
    }
}
