package cloud9.bookcloud.book;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * A book on the reader's shelf. State changes go through {@link #apply} and {@link #changeStatus}
 * so the invariant "finishedOn is set if and only if the book is read" always holds.
 */
@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    private String publisher;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 40)
    private Genre genre;

    private Integer pages;

    @Column(name = "publication_year")
    private Integer publicationYear;

    @Column(length = 13)
    private String isbn;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ReadingStatus status = ReadingStatus.WANT_TO_READ;

    private Integer rating;

    @Column(length = BookInput.MAX_NOTES)
    private String notes;

    @Column(name = "finished_on")
    private LocalDate finishedOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Book() {
        // for JPA
    }

    public static Book create(BookInput input, LocalDate today) {
        Book book = new Book();
        book.apply(input, today);
        return book;
    }

    /** Copies validated input onto this book, normalising free text and the ISBN. */
    public void apply(BookInput input, LocalDate today) {
        this.title = input.getTitle().strip();
        this.author = input.getAuthor().strip();
        this.publisher = trimToNull(input.getPublisher());
        this.genre = input.getGenre();
        this.pages = input.getPages();
        this.publicationYear = input.getPublicationYear();
        this.isbn = Isbn.canonical(input.getIsbn());
        this.rating = input.getRating();
        this.notes = trimToNull(input.getNotes());
        changeStatus(input.getStatus(), today);
    }

    /**
     * Moves the book to another shelf. Finishing a book stamps today's date; moving it away from
     * "read" clears that date. Re-applying the current status keeps the original date.
     */
    public void changeStatus(ReadingStatus newStatus, LocalDate today) {
        if (newStatus == null) {
            throw new IllegalArgumentException("status is required");
        }
        if (newStatus == ReadingStatus.READ) {
            if (this.status != ReadingStatus.READ || this.finishedOn == null) {
                this.finishedOn = today;
            }
        } else {
            this.finishedOn = null;
        }
        this.status = newStatus;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getPublisher() {
        return publisher;
    }

    public Genre getGenre() {
        return genre;
    }

    public Integer getPages() {
        return pages;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public String getIsbn() {
        return isbn;
    }

    public ReadingStatus getStatus() {
        return status;
    }

    public Integer getRating() {
        return rating;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDate getFinishedOn() {
        return finishedOn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
