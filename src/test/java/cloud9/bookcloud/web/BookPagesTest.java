package cloud9.bookcloud.web;

import static cloud9.bookcloud.support.Books.book;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;

import cloud9.bookcloud.book.Book;
import cloud9.bookcloud.book.BookRepository;
import cloud9.bookcloud.book.BookService;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;
import cloud9.bookcloud.support.PostgresTestSupport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Server-rendered pages end to end: controller, validation, service, PostgreSQL, Thymeleaf. */
@SpringBootTest
@AutoConfigureMockMvc
class BookPagesTest extends PostgresTestSupport {

    @Autowired
    MockMvc mvc;

    @Autowired
    BookRepository repository;

    @Autowired
    BookService service;

    @BeforeEach
    void emptyShelf() {
        repository.deleteAll();
    }

    @Test
    void rootAndLegacyHomeRedirectToTheShelf() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/books"));
        mvc.perform(get("/home")).andExpect(redirectedUrl("/books"));
    }

    @Test
    void firstRunShowsTheWelcomeEmptyState() throws Exception {
        mvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your next chapter starts here.")))
                .andExpect(content().string(containsString("Add your first book")));
    }

    @Test
    void creatingABookRedirectsToItsPageWithAConfirmation() throws Exception {
        mvc.perform(post("/books")
                        .param("title", "  Circe ")
                        .param("author", "Madeline Miller")
                        .param("genre", "FANTASY")
                        .param("status", "READING")
                        .param("isbn", "978-0-316-55634-7")
                        .param("pages", "393")
                        .param("rating", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/books/*"))
                .andExpect(flash().attribute("toast", "“Circe” is on your shelf."));

        Book saved = repository.findAll().getFirst();
        assertThat(saved.getTitle()).isEqualTo("Circe");
        assertThat(saved.getIsbn()).isEqualTo("9780316556347");
        assertThat(saved.getRating()).isNull();
        assertThat(saved.getPublisher()).isNull();

        mvc.perform(get("/books/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Madeline Miller")))
                .andExpect(content().string(containsString("https://covers.openlibrary.org/b/isbn/9780316556347-L.jpg")));
    }

    @Test
    void invalidFormIsShownAgainWithFieldErrorsAndKeepsInput() throws Exception {
        mvc.perform(post("/books")
                        .param("title", "")
                        .param("author", "Somebody")
                        .param("genre", "")
                        .param("status", "WANT_TO_READ")
                        .param("pages", "lots")
                        .param("isbn", "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("book", "title", "genre", "pages", "isbn"))
                .andExpect(content().string(containsString("Please fix 4 fields")))
                .andExpect(content().string(containsString("Enter a title.")))
                .andExpect(content().string(containsString("Enter a whole number.")))
                .andExpect(content().string(containsString("value=\"Somebody\"")));

        assertThat(repository.count()).isZero();
    }

    @Test
    void duplicateIsbnIsReportedOnTheField() throws Exception {
        service.create(book("Dune", "Frank Herbert").isbn("9780441172719").build());

        mvc.perform(post("/books")
                        .param("title", "Dune (again)")
                        .param("author", "Frank Herbert")
                        .param("genre", "SCIENCE_FICTION")
                        .param("status", "WANT_TO_READ")
                        .param("isbn", "0-441-17271-7"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("book", "isbn", "duplicate"));
    }

    @Test
    void editingPrefillsTheFormAndSavesChanges() throws Exception {
        Book dune = service.create(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).build());

        mvc.perform(get("/books/{id}/edit", dune.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Frank Herbert\"")))
                .andExpect(content().string(containsString("Save changes")));

        mvc.perform(post("/books/{id}", dune.getId())
                        .param("title", "Dune")
                        .param("author", "Frank Herbert")
                        .param("genre", "SCIENCE_FICTION")
                        .param("status", "READ")
                        .param("rating", "5")
                        .param("notes", "Spice."))
                .andExpect(redirectedUrl("/books/" + dune.getId()));

        Book updated = service.get(dune.getId());
        assertThat(updated.getRating()).isEqualTo(5);
        assertThat(updated.getFinishedOn()).isEqualTo(LocalDate.now());
    }

    @Test
    void changingStatusFromTheDetailPage() throws Exception {
        Book circe = service.create(book("Circe", "Madeline Miller").build());

        mvc.perform(post("/books/{id}/status", circe.getId()).param("status", "READ"))
                .andExpect(redirectedUrl("/books/" + circe.getId()))
                .andExpect(flash().attribute("toast", "Moved to “Read”."));
        assertThat(service.get(circe.getId()).getStatus()).isEqualTo(ReadingStatus.READ);

        mvc.perform(post("/books/{id}/status", circe.getId()).param("status", "on-fire"))
                .andExpect(flash().attribute("toast", "That status is not available."));
        assertThat(service.get(circe.getId()).getStatus()).isEqualTo(ReadingStatus.READ);
    }

    @Test
    void deletingRemovesTheBook() throws Exception {
        Book circe = service.create(book("Circe", "Madeline Miller").build());

        mvc.perform(post("/books/{id}/delete", circe.getId()))
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("toast", "“Circe” was removed from your shelf."));

        assertThat(repository.existsById(circe.getId())).isFalse();
        mvc.perform(post("/books/{id}/delete", circe.getId())).andExpect(status().isNotFound());
    }

    @Test
    void formsPostedFromAnotherSiteAreRejected() throws Exception {
        Book circe = service.create(book("Circe", "Madeline Miller").build());

        mvc.perform(post("/books/{id}/delete", circe.getId()).header("Sec-Fetch-Site", "cross-site"))
                .andExpect(status().isForbidden())
                .andExpect(header().string("X-Frame-Options", "DENY"));
        assertThat(repository.existsById(circe.getId())).isTrue();

        mvc.perform(post("/books/{id}/delete", circe.getId()).header("Sec-Fetch-Site", "same-origin"))
                .andExpect(redirectedUrl("/books"));
        assertThat(repository.existsById(circe.getId())).isFalse();
    }

    @Test
    void shelfFiltersBySearchStatusAndGenre() throws Exception {
        service.create(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).status(ReadingStatus.READ).build());
        service.create(book("Circe", "Madeline Miller").genre(Genre.FANTASY).build());
        service.create(book("The Hobbit", "J. R. R. Tolkien").genre(Genre.FANTASY).status(ReadingStatus.READ).build());

        mvc.perform(get("/books").param("status", "read").param("genre", "fantasy"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("The Hobbit")))
                .andExpect(content().string(not(containsString(">Dune<"))))
                .andExpect(content().string(not(containsString(">Circe<"))));

        mvc.perform(get("/books").param("q", "nothing like this"))
                .andExpect(content().string(containsString("No books match these filters")));
    }

    @Test
    void handEditedQueryStringsNeverBreakThePage() throws Exception {
        service.create(book("Dune", "Frank Herbert").build());

        mvc.perform(get("/books").param("status", "x").param("genre", "y").param("sort", "z").param("page", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dune")));
        mvc.perform(get("/books").param("page", "40"))
                .andExpect(redirectedUrl("/books"));
    }

    @Test
    void insightsSummariseTheShelf() throws Exception {
        service.create(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).status(ReadingStatus.READ)
                .pages(535).rating(4).build());
        service.create(book("Circe", "Madeline Miller").status(ReadingStatus.READING).build());

        mvc.perform(get("/insights"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pages read")))
                .andExpect(content().string(containsString(">535<")))
                .andExpect(content().string(containsString("Science fiction")))
                .andExpect(content().string(containsString("Currently reading")));
    }

    @Test
    void everyResponseCarriesSecurityHeaders() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
    }

    @Test
    void userTextIsEscapedInPages() throws Exception {
        Book evil = service.create(book("<script>alert(1)</script>", "Mallory").build());

        mvc.perform(get("/books/{id}", evil.getId()))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")));
    }
}
