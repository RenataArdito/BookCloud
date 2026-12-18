package cloud9.bookcloud.web;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import cloud9.bookcloud.book.BookSearch;
import cloud9.bookcloud.book.BookSort;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;

import org.springframework.web.util.UriComponentsBuilder;

/**
 * The shelf page's filter state, parsed leniently from the query string (a hand-edited URL never
 * produces an error page) and able to build links that keep the other filters intact.
 *
 * @param page zero-based page index
 */
public record ShelfFilters(String q, ReadingStatus status, Genre genre, BookSort sort, int page) {

    static final String PATH = "/books";

    public static ShelfFilters parse(String q, String status, String genre, String sort, String page) {
        BookSearch search = new BookSearch(q, null, null, null); // reuse its normalisation of q
        return new ShelfFilters(
                search.query(),
                ReadingStatus.fromParam(status).orElse(null),
                Genre.fromParam(genre).orElse(null),
                BookSort.fromParam(sort),
                parsePage(page));
    }

    public BookSearch toSearch() {
        return new BookSearch(q, status, genre, sort);
    }

    public boolean isFiltered() {
        return toSearch().isFiltered();
    }

    /** Link to another page of the same result set; {@code pageNumber} is one-based. */
    public String pageUrl(int pageNumber) {
        return build(status, genre, Math.max(pageNumber - 1, 0));
    }

    /** Link to a status tab; {@code null} means "all". Other filters are kept, paging restarts. */
    public String statusUrl(ReadingStatus target) {
        return build(target, genre, 0);
    }

    public String clearUrl() {
        return PATH;
    }

    /**
     * One-based page numbers to show around {@code current}: always the first and last page, the
     * current page with one neighbour on each side, and {@code null} where a gap is collapsed.
     * Example for page 6 of 12: {@code 1 … 5 6 7 … 12}.
     */
    public List<Integer> pageWindow(int current, int total) {
        List<Integer> pages = new ArrayList<>();
        Integer previous = null;
        for (int n = 1; n <= total; n++) {
            boolean visible = n == 1 || n == total || Math.abs(n - current) <= 1 || total <= 7;
            if (!visible) {
                continue;
            }
            if (previous != null && n - previous > 1) {
                pages.add(n - previous == 2 ? previous + 1 : null);
            }
            pages.add(n);
            previous = n;
        }
        return pages;
    }

    private String build(ReadingStatus targetStatus, Genre targetGenre, int targetPage) {
        UriComponentsBuilder uri = UriComponentsBuilder.fromPath(PATH);
        // The free-text query goes through a URI variable so it is encoded strictly ("+", "&", "=").
        if (q != null) {
            uri.queryParam("q", "{q}");
        }
        uri.queryParamIfPresent("status", Optional.ofNullable(targetStatus).map(ReadingStatus::getSlug))
                .queryParamIfPresent("genre", Optional.ofNullable(targetGenre).map(g -> g.name().toLowerCase(Locale.ROOT)));
        if (sort != BookSort.DEFAULT) {
            uri.queryParam("sort", sort.getParam());
        }
        if (targetPage > 0) {
            uri.queryParam("page", targetPage + 1);
        }
        return uri.encode().buildAndExpand(Collections.singletonMap("q", q)).toUriString();
    }

    private static int parsePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Math.max(Integer.parseInt(raw.trim()) - 1, 0);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
