package cloud9.bookcloud.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BookSearchTest {

    @Test
    void blankQueryMeansNoFilter() {
        BookSearch search = new BookSearch("   ", null, null, null);
        assertThat(search.query()).isNull();
        assertThat(search.isFiltered()).isFalse();
        assertThat(search.sort()).isEqualTo(BookSort.DEFAULT);
    }

    @Test
    void queryIsTrimmedAndCapped() {
        BookSearch search = new BookSearch("  " + "a".repeat(500) + "  ", null, null, null);
        assertThat(search.query()).hasSize(BookSearch.MAX_QUERY_LENGTH);
    }

    @Test
    void likeMetacharactersAreEscaped() {
        assertThat(BookSearch.escapeLike("50%_off\\")).isEqualTo("50\\%\\_off\\\\");
    }

    @Test
    void enumsParseLeniently() {
        assertThat(ReadingStatus.fromParam("reading")).contains(ReadingStatus.READING);
        assertThat(ReadingStatus.fromParam("WANT_TO_READ")).contains(ReadingStatus.WANT_TO_READ);
        assertThat(ReadingStatus.fromParam("nope")).isEmpty();
        assertThat(Genre.fromParam("science_fiction")).contains(Genre.SCIENCE_FICTION);
        assertThat(Genre.fromParam(null)).isEmpty();
        assertThat(BookSort.fromParam("Rating")).isEqualTo(BookSort.RATING);
        assertThat(BookSort.fromParam("drop table")).isEqualTo(BookSort.DEFAULT);
    }
}
