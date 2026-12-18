package cloud9.bookcloud.book;

import static cloud9.bookcloud.support.Books.book;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 14);

    private BookRepository repository;
    private BookService service;

    @BeforeEach
    void setUp() {
        repository = mock(BookRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new BookService(repository, clock);
        when(repository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createRejectsAnIsbnAlreadyOnTheShelf() {
        when(repository.existsByIsbn("9780141439518")).thenReturn(true);

        assertThatThrownBy(() -> service.create(book("Pride and Prejudice", "Jane Austen").isbn("978-0-14-143951-8").build()))
                .isInstanceOf(DuplicateIsbnException.class)
                .hasMessageContaining("9780141439518");
        verify(repository, never()).save(any());
    }

    @Test
    void createUsesTheClockForTheFinishDate() {
        Book created = service.create(book("Dune", "Frank Herbert").status(ReadingStatus.READ).build());
        assertThat(created.getFinishedOn()).isEqualTo(TODAY);
    }

    @Test
    void updateAllowsKeepingTheSameIsbn() {
        Book existing = Book.create(book("Dune", "Frank Herbert").isbn("9780441172719").build(), TODAY);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.existsByIsbnAndIdNot("9780441172719", 7L)).thenReturn(false);

        Book updated = service.update(7L, book("Dune", "Frank Herbert").isbn("9780441172719").rating(5).build());

        assertThat(updated.getRating()).isEqualTo(5);
    }

    @Test
    void updateRejectsAnIsbnUsedByAnotherBook() {
        Book existing = Book.create(book("Dune", "Frank Herbert").build(), TODAY);
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.existsByIsbnAndIdNot("9780441172719", 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(7L, book("Dune", "Frank Herbert").isbn("9780441172719").build()))
                .isInstanceOf(DuplicateIsbnException.class);
    }

    @Test
    void missingBooksRaiseNotFound() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(404L)).isInstanceOf(BookNotFoundException.class);
        assertThatThrownBy(() -> service.changeStatus(404L, ReadingStatus.READ)).isInstanceOf(BookNotFoundException.class);
        assertThatThrownBy(() -> service.delete(404L)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void statsFillMissingStatusesAndUseTheCurrentYear() {
        when(repository.countByStatus()).thenReturn(List.of(new LibraryStats.StatusCount(ReadingStatus.READ, 3)));
        when(repository.countByGenre()).thenReturn(List.of(
                new LibraryStats.GenreCount(Genre.FANTASY, 2), new LibraryStats.GenreCount(Genre.POETRY, 1)));
        when(repository.sumPagesByStatus(ReadingStatus.READ)).thenReturn(900L);
        when(repository.averageRating()).thenReturn(4.25);
        when(repository.countByStatusAndFinishedOnGreaterThanEqual(ReadingStatus.READ, LocalDate.of(2026, 1, 1)))
                .thenReturn(2L);

        LibraryStats stats = service.stats();

        assertThat(stats.totalBooks()).isEqualTo(3);
        assertThat(stats.count(ReadingStatus.READ)).isEqualTo(3);
        assertThat(stats.count(ReadingStatus.READING)).isZero();
        assertThat(stats.percentOf(ReadingStatus.READ)).isEqualTo(100);
        assertThat(stats.relativeWidth(stats.byGenre().get(1))).isEqualTo(50);
        assertThat(stats.finishedThisYear()).isEqualTo(2);
        assertThat(stats.year()).isEqualTo(2026);
    }

    @Test
    void emptyShelfStatsAreSafe() {
        when(repository.averageRating()).thenReturn(null); // AVG over no rows is NULL in SQL

        LibraryStats stats = service.stats();

        assertThat(stats.isEmpty()).isTrue();
        assertThat(stats.percentOf(ReadingStatus.READ)).isZero();
        assertThat(stats.averageRating()).isNull();
    }
}
