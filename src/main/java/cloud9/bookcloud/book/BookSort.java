package cloud9.bookcloud.book;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Root;

/**
 * Whitelisted orderings for the catalogue. Optional columns sort "nulls last" via a portable
 * CASE expression (PostgreSQL would otherwise put NULLs first on descending sorts).
 * Every ordering ends with a unique key so pagination is stable.
 */
public enum BookSort {

    RECENT("Recently added"),
    TITLE("Title A–Z"),
    AUTHOR("Author A–Z"),
    RATING("Highest rated"),
    FINISHED("Recently finished");

    public static final BookSort DEFAULT = RECENT;

    private final String label;

    BookSort(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public String getParam() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BookSort fromParam(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT;
        }
        return Arrays.stream(values())
                .filter(s -> s.name().equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElse(DEFAULT);
    }

    List<Order> toOrders(Root<Book> book, CriteriaBuilder cb) {
        Expression<String> title = cb.lower(book.get("title"));
        return switch (this) {
            case RECENT -> List.of(cb.desc(book.get("createdAt")), cb.desc(book.get("id")));
            case TITLE -> List.of(cb.asc(title), cb.asc(book.get("id")));
            case AUTHOR -> List.of(cb.asc(cb.lower(book.get("author"))), cb.asc(title), cb.asc(book.get("id")));
            case RATING -> List.of(nullsLast(cb, book.get("rating")), cb.desc(book.get("rating")),
                    cb.asc(title), cb.asc(book.get("id")));
            case FINISHED -> List.of(nullsLast(cb, book.get("finishedOn")), cb.desc(book.get("finishedOn")),
                    cb.desc(book.get("id")));
        };
    }

    private static Order nullsLast(CriteriaBuilder cb, Expression<?> expression) {
        return cb.asc(cb.selectCase().when(cb.isNull(expression), 1).otherwise(0));
    }
}
