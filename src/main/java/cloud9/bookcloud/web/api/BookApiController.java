package cloud9.bookcloud.web.api;

import java.net.URI;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import cloud9.bookcloud.book.Book;
import cloud9.bookcloud.book.BookInput;
import cloud9.bookcloud.book.BookSearch;
import cloud9.bookcloud.book.BookService;
import cloud9.bookcloud.book.BookSort;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;
import cloud9.bookcloud.web.CoverImages;

import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api")
@Tag(name = "Books", description = "Catalogue and reading status")
public class BookApiController {

    private final BookService service;
    private final CoverImages covers;

    public BookApiController(BookService service, CoverImages covers) {
        this.service = service;
        this.covers = covers;
    }

    @GetMapping("/books")
    @Operation(summary = "Search the shelf",
            description = "All filters are optional. `q` matches title, author, publisher or ISBN.")
    public PagedModel<BookResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) ReadingStatus status,
            @RequestParam(required = false) Genre genre,
            @RequestParam(defaultValue = "RECENT") BookSort sort,
            @Parameter(description = "Zero-based page index")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.search(new BookSearch(q, status, genre, sort), page, size).map(this::toResponse));
    }

    @GetMapping("/books/{id}")
    @Operation(summary = "Get one book")
    public BookResponse get(@PathVariable long id) {
        return toResponse(service.get(id));
    }

    @PostMapping("/books")
    @Operation(summary = "Add a book")
    public ResponseEntity<BookResponse> create(@Valid @RequestBody BookInput input) {
        Book book = service.create(input);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(book.getId()).toUri();
        return ResponseEntity.created(location).body(toResponse(book));
    }

    @PutMapping("/books/{id}")
    @Operation(summary = "Replace a book's details")
    public BookResponse update(@PathVariable long id, @Valid @RequestBody BookInput input) {
        return toResponse(service.update(id, input));
    }

    @PatchMapping("/books/{id}/status")
    @Operation(summary = "Move a book to another shelf",
            description = "Moving to READ stamps today's date as `finishedOn`; moving away clears it.")
    public BookResponse changeStatus(@PathVariable long id, @Valid @RequestBody StatusChange change) {
        return toResponse(service.changeStatus(id, change.status()));
    }

    @DeleteMapping("/books/{id}")
    @Operation(summary = "Remove a book")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Shelf statistics")
    public StatsResponse stats() {
        return StatsResponse.of(service.stats());
    }

    private BookResponse toResponse(Book book) {
        return BookResponse.of(book, covers.url(book));
    }
}
