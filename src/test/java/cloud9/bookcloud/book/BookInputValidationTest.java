package cloud9.bookcloud.book;

import static cloud9.bookcloud.support.Books.book;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Year;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class BookInputValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private Set<String> invalidFields(BookInput input) {
        return validator.validate(input).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void minimalBookIsValid() {
        assertThat(invalidFields(book("Circe", "Madeline Miller").build())).isEmpty();
    }

    @Test
    void titleAuthorGenreAndStatusAreRequired() {
        BookInput input = book(" ", "").build();
        input.setGenre(null);
        input.setStatus(null);

        assertThat(invalidFields(input)).containsExactlyInAnyOrder("title", "author", "genre", "status");
    }

    @Test
    void numbersMustBeInRange() {
        assertThat(invalidFields(book("A", "B").pages(0).rating(6).build())).containsExactlyInAnyOrder("pages", "rating");
        assertThat(invalidFields(book("A", "B").pages(BookInput.MAX_PAGES + 1).rating(0).build()))
                .containsExactlyInAnyOrder("pages", "rating");
        assertThat(invalidFields(book("A", "B").pages(1).rating(1).build())).isEmpty();
    }

    @Test
    void publicationYearAllowsNextYearButNotLater() {
        int next = Year.now().getValue() + 1;
        assertThat(invalidFields(book("A", "B").year(next).build())).isEmpty();
        assertThat(invalidFields(book("A", "B").year(next + 1).build())).containsExactly("publicationYear");
        assertThat(invalidFields(book("A", "B").year(PublicationYear.EARLIEST - 1).build())).containsExactly("publicationYear");
    }

    @Test
    void isbnIsOptionalButMustBeValidWhenGiven() {
        assertThat(invalidFields(book("A", "B").isbn("").build())).isEmpty();
        assertThat(invalidFields(book("A", "B").isbn("978-0-14-143951-8").build())).isEmpty();
        assertThat(invalidFields(book("A", "B").isbn("978-0-14-143951-9").build())).containsExactly("isbn");
    }

    @Test
    void notesAndTextFieldsHaveLengthLimits() {
        assertThat(invalidFields(book("A", "B").notes("x".repeat(BookInput.MAX_NOTES + 1)).build()))
                .containsExactly("notes");
        assertThat(invalidFields(book("x".repeat(256), "B").build())).containsExactly("title");
    }

    @Test
    void messagesAreWrittenForPeople() {
        BookInput input = book("", "B").build();
        assertThat(validator.validate(input)).extracting(ConstraintViolation::getMessage).containsExactly("Enter a title.");
    }
}
