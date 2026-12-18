package cloud9.bookcloud.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class IsbnTest {

    @ParameterizedTest
    @CsvSource({
            "978-0-14-143951-8, 9780141439518",
            "' 0 306 40615 2 ', 0306406152",
            "080442957x, 080442957X",
    })
    void normalizeRemovesSeparatorsAndUppercasesCheckDigit(String raw, String expected) {
        assertThat(Isbn.normalize(raw)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "- -"})
    void normalizeTurnsBlankIntoNull(String raw) {
        assertThat(Isbn.normalize(raw)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"9780141439518", "978-0-14-143951-8", "0306406152", "0-8044-2957-X", "080442957x"})
    void acceptsValidIsbn10And13(String isbn) {
        assertThat(Isbn.isValid(isbn)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"9780141439519", "0306406153", "12345", "97801414395181", "X306406152", "978014143951X", "abcdefghij"})
    void rejectsWrongChecksumLengthOrCharacters(String isbn) {
        assertThat(Isbn.isValid(isbn)).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "0-441-17271-7, 9780441172719",
            "0306406152, 9780306406157",
            "080442957X, 9780804429573",
            "978-0-14-143951-8, 9780141439518",
            "0306406153, 0306406153",
    })
    void canonicalFormConvertsValidIsbn10ToIsbn13(String raw, String expected) {
        assertThat(Isbn.canonical(raw)).isEqualTo(expected);
        assertThat(Isbn.canonical(expected)).isEqualTo(expected);
    }
}
