package cloud9.bookcloud.book;

import static cloud9.bookcloud.support.Books.book;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class BookTest {

    private static final LocalDate MAY_1 = LocalDate.of(2026, 5, 1);
    private static final LocalDate JUNE_9 = LocalDate.of(2026, 6, 9);

    @Test
    void createNormalisesFreeTextAndIsbn() {
        Book created = Book.create(book("  Circe ", " Madeline Miller ")
                .publisher("   ").notes("  loved it  ").isbn("978-0-316-55634-7").build(), MAY_1);

        assertThat(created.getTitle()).isEqualTo("Circe");
        assertThat(created.getAuthor()).isEqualTo("Madeline Miller");
        assertThat(created.getPublisher()).isNull();
        assertThat(created.getNotes()).isEqualTo("loved it");
        assertThat(created.getIsbn()).isEqualTo("9780316556347");
    }

    @Test
    void finishingABookStampsTheDate() {
        Book created = Book.create(book("Dune", "Frank Herbert").build(), MAY_1);
        assertThat(created.getFinishedOn()).isNull();

        created.changeStatus(ReadingStatus.READ, JUNE_9);

        assertThat(created.getStatus()).isEqualTo(ReadingStatus.READ);
        assertThat(created.getFinishedOn()).isEqualTo(JUNE_9);
    }

    @Test
    void creatingAnAlreadyReadBookStampsTheDate() {
        Book created = Book.create(book("Dune", "Frank Herbert").status(ReadingStatus.READ).build(), MAY_1);
        assertThat(created.getFinishedOn()).isEqualTo(MAY_1);
    }

    @Test
    void reapplyingReadKeepsTheOriginalFinishDate() {
        Book created = Book.create(book("Dune", "Frank Herbert").status(ReadingStatus.READ).build(), MAY_1);

        created.changeStatus(ReadingStatus.READ, JUNE_9);
        created.apply(book("Dune", "Frank Herbert").status(ReadingStatus.READ).rating(5).build(), JUNE_9);

        assertThat(created.getFinishedOn()).isEqualTo(MAY_1);
        assertThat(created.getRating()).isEqualTo(5);
    }

    @Test
    void leavingReadClearsTheFinishDate() {
        Book created = Book.create(book("Dune", "Frank Herbert").status(ReadingStatus.READ).build(), MAY_1);

        created.changeStatus(ReadingStatus.READING, JUNE_9);

        assertThat(created.getFinishedOn()).isNull();
    }

    @Test
    void statusIsRequired() {
        Book created = Book.create(book("Dune", "Frank Herbert").build(), MAY_1);
        assertThatThrownBy(() -> created.changeStatus(null, MAY_1)).isInstanceOf(IllegalArgumentException.class);
    }
}
