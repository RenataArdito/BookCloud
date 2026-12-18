package cloud9.bookcloud;

import static org.assertj.core.api.Assertions.assertThat;

import cloud9.bookcloud.book.BookRepository;
import cloud9.bookcloud.book.ReadingStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * The zero-setup "dev" profile: in-memory H2 in PostgreSQL mode, the same Flyway migrations,
 * Hibernate schema validation, and the demo shelf. If this passes, {@code ./mvnw spring-boot:run
 * -Dspring-boot.run.profiles=dev} works on a fresh clone.
 */
@SpringBootTest
@ActiveProfiles("dev")
class BookCloudApplicationTests {

    @Autowired
    BookRepository repository;

    @Test
    void devProfileStartsWithTheDemoShelf() {
        assertThat(repository.count()).isEqualTo(12);
        assertThat(repository.countByStatus()).anySatisfy(count -> {
            assertThat(count.status()).isEqualTo(ReadingStatus.READING);
            assertThat(count.count()).isEqualTo(2);
        });
    }
}
