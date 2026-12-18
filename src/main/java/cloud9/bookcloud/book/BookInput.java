package cloud9.bookcloud.book;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validated data for creating or updating a book. Shared by the HTML form and the JSON API so
 * both entry points enforce exactly the same rules.
 */
public class BookInput {

    public static final int MAX_PAGES = 20_000;
    public static final int MAX_NOTES = 2_000;

    @NotBlank(message = "Enter a title.")
    @Size(max = 255, message = "Keep the title under 255 characters.")
    private String title;

    @NotBlank(message = "Enter an author.")
    @Size(max = 255, message = "Keep the author under 255 characters.")
    private String author;

    @Size(max = 255, message = "Keep the publisher under 255 characters.")
    private String publisher;

    @NotNull(message = "Choose a genre.")
    private Genre genre;

    @Min(value = 1, message = "Pages must be at least 1.")
    @Max(value = MAX_PAGES, message = "That is more pages than any book we know of.")
    private Integer pages;

    @PublicationYear
    private Integer publicationYear;

    @ValidIsbn
    private String isbn;

    @NotNull(message = "Choose a reading status.")
    private ReadingStatus status = ReadingStatus.WANT_TO_READ;

    @Min(value = 1, message = "Ratings go from 1 to 5.")
    @Max(value = 5, message = "Ratings go from 1 to 5.")
    private Integer rating;

    @Size(max = MAX_NOTES, message = "Keep notes under 2,000 characters.")
    private String notes;

    /** Pre-fills an edit form from an existing book. */
    public static BookInput from(Book book) {
        BookInput input = new BookInput();
        input.title = book.getTitle();
        input.author = book.getAuthor();
        input.publisher = book.getPublisher();
        input.genre = book.getGenre();
        input.pages = book.getPages();
        input.publicationYear = book.getPublicationYear();
        input.isbn = book.getIsbn();
        input.status = book.getStatus();
        input.rating = book.getRating();
        input.notes = book.getNotes();
        return input;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public Genre getGenre() {
        return genre;
    }

    public void setGenre(Genre genre) {
        this.genre = genre;
    }

    public Integer getPages() {
        return pages;
    }

    public void setPages(Integer pages) {
        this.pages = pages;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public ReadingStatus getStatus() {
        return status;
    }

    public void setStatus(ReadingStatus status) {
        this.status = status;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
