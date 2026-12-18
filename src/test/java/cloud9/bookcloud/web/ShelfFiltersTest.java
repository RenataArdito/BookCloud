package cloud9.bookcloud.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import cloud9.bookcloud.book.BookSort;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;

import org.junit.jupiter.api.Test;

class ShelfFiltersTest {

    @Test
    void parsesHandEditedUrlsWithoutFailing() {
        ShelfFilters filters = ShelfFilters.parse("  dune ", "bogus", "SCIENCE_FICTION", "sideways", "-3");

        assertThat(filters.q()).isEqualTo("dune");
        assertThat(filters.status()).isNull();
        assertThat(filters.genre()).isEqualTo(Genre.SCIENCE_FICTION);
        assertThat(filters.sort()).isEqualTo(BookSort.DEFAULT);
        assertThat(filters.page()).isZero();
        assertThat(ShelfFilters.parse(null, null, null, null, "99999999999").page()).isZero();
        assertThat(ShelfFilters.parse(null, null, null, null, "3").page()).isEqualTo(2);
    }

    @Test
    void linksKeepOtherFiltersAndEncodeTheQuery() {
        ShelfFilters filters = ShelfFilters.parse("pride & prejudice", "read", "classics", "title", "2");

        assertThat(filters.pageUrl(3))
                .isEqualTo("/books?q=pride%20%26%20prejudice&status=read&genre=classics&sort=title&page=3");
        assertThat(filters.statusUrl(ReadingStatus.READING))
                .isEqualTo("/books?q=pride%20%26%20prejudice&status=reading&genre=classics&sort=title");
        assertThat(filters.statusUrl(null)).isEqualTo("/books?q=pride%20%26%20prejudice&genre=classics&sort=title");
        assertThat(filters.clearUrl()).isEqualTo("/books");
    }

    @Test
    void queryIsEncodedStrictly() {
        assertThat(ShelfFilters.parse("c++ & a=b", null, null, null, null).pageUrl(2))
                .isEqualTo("/books?q=c%2B%2B%20%26%20a%3Db&page=2");
    }

    @Test
    void firstPageAndDefaultSortAreLeftOutOfLinks() {
        assertThat(ShelfFilters.parse(null, null, null, "recent", null).pageUrl(1)).isEqualTo("/books");
    }

    @Test
    void pageWindowCollapsesLongRanges() {
        ShelfFilters filters = ShelfFilters.parse(null, null, null, null, null);

        assertThat(filters.pageWindow(1, 5)).containsExactly(1, 2, 3, 4, 5);
        assertThat(filters.pageWindow(6, 12)).containsExactly(1, null, 5, 6, 7, null, 12);
        assertThat(filters.pageWindow(1, 12)).containsExactly(1, 2, null, 12);
        assertThat(filters.pageWindow(3, 12)).isEqualTo(Arrays.asList(1, 2, 3, 4, null, 12));
    }
}
