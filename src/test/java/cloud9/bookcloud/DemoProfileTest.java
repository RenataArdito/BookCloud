package cloud9.bookcloud;

import static org.assertj.core.api.Assertions.assertThat;

import cloud9.bookcloud.book.BookRepository;
import cloud9.bookcloud.support.PostgresTestSupport;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The "demo" seed on PostgreSQL (as used with docker-compose), in its own database. */
@SpringBootTest
@ActiveProfiles("demo")
class DemoProfileTest {

    @DynamicPropertySource
    static void demoDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> PostgresTestSupport.databaseUrl("demo_profile"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
    }

    @Autowired
    BookRepository repository;

    @Autowired
    Flyway flyway;

    @Test
    void seedsAnEmptyShelfOnceAndNeverDuplicates() {
        assertThat(repository.count()).isEqualTo(12);

        flyway.migrate(); // what every restart does

        assertThat(repository.count()).isEqualTo(12);
        assertThat(flyway.info().applied()).extracting(m -> m.getVersion().getVersion()).containsExactly("1");
    }
}
