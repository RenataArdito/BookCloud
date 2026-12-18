package cloud9.bookcloud.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

/**
 * Catalogue search criteria. All parts are optional; {@code query} matches title, author,
 * publisher (case-insensitive substring) or ISBN.
 */
public record BookSearch(String query, ReadingStatus status, Genre genre, BookSort sort) {

    public static final int MAX_QUERY_LENGTH = 100;

    public BookSearch {
        query = (query == null || query.isBlank()) ? null : truncate(query.strip());
        sort = (sort == null) ? BookSort.DEFAULT : sort;
    }

    public static BookSearch all() {
        return new BookSearch(null, null, null, BookSort.DEFAULT);
    }

    public boolean isFiltered() {
        return query != null || status != null || genre != null;
    }

    Specification<Book> toSpecification() {
        return (book, criteria, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null) {
                String pattern = "%" + escapeLike(query.toLowerCase(Locale.ROOT)) + "%";
                List<Predicate> anyField = new ArrayList<>(List.of(
                        cb.like(cb.lower(book.get("title")), pattern, '\\'),
                        cb.like(cb.lower(book.get("author")), pattern, '\\'),
                        cb.like(cb.lower(book.get("publisher")), pattern, '\\')));
                String isbnFragment = Isbn.canonical(query);
                if (isbnFragment != null && isbnFragment.matches("[\\dX]{4,13}")) {
                    anyField.add(cb.like(book.get("isbn"), "%" + isbnFragment + "%"));
                }
                predicates.add(cb.or(anyField.toArray(Predicate[]::new)));
            }
            if (status != null) {
                predicates.add(cb.equal(book.get("status"), status));
            }
            if (genre != null) {
                predicates.add(cb.equal(book.get("genre"), genre));
            }
            // Count queries share this specification; ordering only applies to the row query.
            if (criteria != null && !isCountQuery(criteria.getResultType())) {
                criteria.orderBy(sort.toOrders(book, cb));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean isCountQuery(Class<?> resultType) {
        return Long.class.equals(resultType) || long.class.equals(resultType);
    }

    /** Treats user input literally: {@code 100%} must not behave as a wildcard. */
    static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String truncate(String value) {
        return value.length() > MAX_QUERY_LENGTH ? value.substring(0, MAX_QUERY_LENGTH) : value;
    }
}
