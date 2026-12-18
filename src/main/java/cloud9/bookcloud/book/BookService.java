package cloud9.bookcloud.book;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Use cases for the reader's shelf. Input is expected to be validated already. */
@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository books;
    private final Clock clock;

    public BookService(BookRepository books, Clock clock) {
        this.books = books;
        this.clock = clock;
    }

    public Page<Book> search(BookSearch search, int page, int size) {
        // Unsorted on purpose: ordering is applied by the specification (see BookSort).
        return books.findAll(search.toSpecification(), PageRequest.of(Math.max(page, 0), size));
    }

    public Book get(long id) {
        return books.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    public List<Book> currentlyReading() {
        return books.findTop6ByStatusOrderByUpdatedAtDesc(ReadingStatus.READING);
    }

    @Transactional
    public Book create(BookInput input) {
        String isbn = Isbn.canonical(input.getIsbn());
        if (isbn != null && books.existsByIsbn(isbn)) {
            throw new DuplicateIsbnException(isbn);
        }
        return books.save(Book.create(input, today()));
    }

    @Transactional
    public Book update(long id, BookInput input) {
        Book book = get(id);
        String isbn = Isbn.canonical(input.getIsbn());
        if (isbn != null && books.existsByIsbnAndIdNot(isbn, id)) {
            throw new DuplicateIsbnException(isbn);
        }
        book.apply(input, today());
        return book;
    }

    @Transactional
    public Book changeStatus(long id, ReadingStatus status) {
        Book book = get(id);
        book.changeStatus(status, today());
        return book;
    }

    @Transactional
    public void delete(long id) {
        books.delete(get(id));
    }

    public LibraryStats stats() {
        LocalDate today = today();
        Map<ReadingStatus, Long> byStatus = books.countByStatus().stream()
                .collect(Collectors.toMap(LibraryStats.StatusCount::status, LibraryStats.StatusCount::count));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new LibraryStats(
                total,
                byStatus,
                books.countByGenre(),
                books.sumPagesByStatus(ReadingStatus.READ),
                books.averageRating(),
                books.countByStatusAndFinishedOnGreaterThanEqual(ReadingStatus.READ, today.withDayOfYear(1)),
                today.getYear());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
