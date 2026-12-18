package cloud9.bookcloud.book;

import static cloud9.bookcloud.support.Books.book;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import cloud9.bookcloud.support.Books;
import cloud9.bookcloud.support.PostgresTestSupport;

import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Queries, ordering and constraints against real PostgreSQL with the Flyway schema. */
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BookRepositoryTest extends PostgresTestSupport {

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 10);

    @Autowired
    BookRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        // The server is shared with the web tests, which may have left books behind (test classes run in
        // filesystem order, which differs between operating systems). Rolled back with the test transaction.
        repository.deleteAllInBatch();
        save(book("The Hobbit", "J. R. R. Tolkien").genre(Genre.FANTASY).status(ReadingStatus.READ)
                .rating(5).pages(310).isbn("978-0-547-92822-7"));
        save(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).status(ReadingStatus.READ)
                .rating(3).pages(535).publisher("Ace"));
        save(book("Circe", "Madeline Miller").genre(Genre.FANTASY).status(ReadingStatus.READING).pages(393));
        save(book("100% Wolf", "Steve Lyons").genre(Genre.CHILDRENS));
        save(book("Klara and the Sun", "Kazuo Ishiguro").genre(Genre.LITERARY_FICTION));
    }

    private Book save(Books builder) {
        return repository.saveAndFlush(Book.create(builder.build(), TODAY));
    }

    private List<String> titles(BookSearch search) {
        return repository.findAll(search.toSpecification(), PageRequest.of(0, 50))
                .map(Book::getTitle).getContent();
    }

    @Test
    void searchIsCaseInsensitiveAcrossTitleAuthorAndPublisher() {
        assertThat(titles(new BookSearch("DUNE", null, null, null))).containsExactly("Dune");
        assertThat(titles(new BookSearch("miller", null, null, null))).containsExactly("Circe");
        assertThat(titles(new BookSearch("ace", null, null, null))).containsExactly("Dune");
    }

    @Test
    void searchTreatsLikeWildcardsLiterally() {
        assertThat(titles(new BookSearch("100%", null, null, null))).containsExactly("100% Wolf");
        assertThat(titles(new BookSearch("%", null, null, null))).containsExactly("100% Wolf");
        assertThat(titles(new BookSearch("_", null, null, null))).isEmpty();
    }

    @Test
    void searchMatchesIsbnWithOrWithoutHyphens() {
        assertThat(titles(new BookSearch("9780547928227", null, null, null))).containsExactly("The Hobbit");
        assertThat(titles(new BookSearch("978-0-547", null, null, null))).containsExactly("The Hobbit");
    }

    @Test
    void filtersCombineWithSearch() {
        assertThat(titles(new BookSearch(null, ReadingStatus.READ, null, BookSort.TITLE)))
                .containsExactly("Dune", "The Hobbit");
        assertThat(titles(new BookSearch(null, null, Genre.FANTASY, BookSort.TITLE)))
                .containsExactly("Circe", "The Hobbit");
        assertThat(titles(new BookSearch("circe", ReadingStatus.READ, null, null))).isEmpty();
    }

    @Test
    void ratingSortPutsUnratedBooksLast() {
        List<String> titles = titles(new BookSearch(null, null, null, BookSort.RATING));
        assertThat(titles).startsWith("The Hobbit", "Dune");
        assertThat(titles.subList(2, 5)).containsExactly("100% Wolf", "Circe", "Klara and the Sun");
    }

    @Test
    void authorSortIsCaseInsensitive() {
        assertThat(titles(new BookSearch(null, null, null, BookSort.AUTHOR)))
                .containsExactly("Dune", "The Hobbit", "Klara and the Sun", "Circe", "100% Wolf");
    }

    @Test
    void paginationCountsTheWholeResultSet() {
        Page<Book> page = repository.findAll(BookSearch.all().toSpecification(), PageRequest.of(1, 2));
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent()).hasSize(2);
    }

    @Test
    void aggregatesForStatistics() {
        assertThat(repository.countByStatus())
                .extracting(LibraryStats.StatusCount::status, LibraryStats.StatusCount::count)
                .containsExactlyInAnyOrder(
                        Tuple.tuple(ReadingStatus.READ, 2L),
                        Tuple.tuple(ReadingStatus.READING, 1L),
                        Tuple.tuple(ReadingStatus.WANT_TO_READ, 2L));
        assertThat(repository.countByGenre().getFirst())
                .isEqualTo(new LibraryStats.GenreCount(Genre.FANTASY, 2));
        assertThat(repository.sumPagesByStatus(ReadingStatus.READ)).isEqualTo(845);
        assertThat(repository.averageRating()).isEqualTo(4.0);
        assertThat(repository.countByStatusAndFinishedOnGreaterThanEqual(ReadingStatus.READ, TODAY.withDayOfYear(1)))
                .isEqualTo(2);
    }

    @Test
    void databaseRejectsDuplicateIsbn() {
        assertThatThrownBy(() -> save(book("The Hobbit (again)", "Tolkien").isbn("9780547928227")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsFinishDateOnUnreadBook() {
        assertThatThrownBy(() -> jdbc.update(
                "UPDATE books SET finished_on = CURRENT_DATE WHERE status = 'WANT_TO_READ'"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void auditTimestampsAreSet() {
        Book book = repository.findAll().getFirst();
        assertThat(book.getCreatedAt()).isNotNull();
        assertThat(book.getUpdatedAt()).isNotNull();
    }
}
