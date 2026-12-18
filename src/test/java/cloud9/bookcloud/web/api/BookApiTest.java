package cloud9.bookcloud.web.api;

import static cloud9.bookcloud.support.Books.book;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/** JSON API contract, including RFC 9457 error bodies, against real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
class BookApiTest extends PostgresTestSupport {

    private static final MediaType PROBLEM = MediaType.APPLICATION_PROBLEM_JSON;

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
    void createReturns201WithLocationAndNormalisedData() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": " Dune ", "author": "Frank Herbert", "genre": "SCIENCE_FICTION",
                         "status": "READ", "isbn": "978-0-441-17271-9", "pages": 535, "rating": 4}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern(".*/api/books/\\d+")))
                .andExpect(jsonPath("$.title").value("Dune"))
                .andExpect(jsonPath("$.isbn").value("9780441172719"))
                .andExpect(jsonPath("$.status").value("READ"))
                .andExpect(jsonPath("$.finishedOn").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.coverUrl").value(endsWith("/b/isbn/9780441172719-M.jpg?default=false")))
                .andExpect(jsonPath("$.createdAt").isString());
    }

    @Test
    void invalidBodyReturnsProblemDetailWithFieldErrors() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "", "author": "X", "genre": "FANTASY", "rating": 9}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.title").value("Invalid book data"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[?(@.field == 'rating')].message").value("Ratings go from 1 to 5."));
    }

    @Test
    void unknownEnumOrMalformedJsonIsABadRequest() throws Exception {
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"A\", \"author\": \"B\", \"genre\": \"COOKING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM));
        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateIsbnIsAConflict() throws Exception {
        service.create(book("Dune", "Frank Herbert").isbn("9780441172719").build());

        mvc.perform(post("/api/books").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Dune", "author": "Frank Herbert", "genre": "SCIENCE_FICTION", "isbn": "0441172717"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate ISBN"))
                .andExpect(jsonPath("$.errors[0].field").value("isbn"));
    }

    @Test
    void missingBookIsA404Problem() throws Exception {
        mvc.perform(get("/api/books/{id}", 4242))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM))
                .andExpect(jsonPath("$.detail").value("No book with id 4242"));
        mvc.perform(get("/api/books/not-a-number")).andExpect(status().isBadRequest());
    }

    @Test
    void updateReplacesDetails() throws Exception {
        Book circe = service.create(book("Circe", "M. Miller").build());

        mvc.perform(put("/api/books/{id}", circe.getId()).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title": "Circe", "author": "Madeline Miller", "genre": "FANTASY", "status": "READING"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.author").value("Madeline Miller"))
                .andExpect(jsonPath("$.status").value("READING"))
                .andExpect(jsonPath("$.finishedOn").value(nullValue()));
    }

    @Test
    void patchStatusMovesTheBook() throws Exception {
        Book circe = service.create(book("Circe", "Madeline Miller").build());

        mvc.perform(patch("/api/books/{id}/status", circe.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"READ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READ"))
                .andExpect(jsonPath("$.finishedOn").value(LocalDate.now().toString()));

        mvc.perform(patch("/api/books/{id}/status", circe.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturns204ThenTheBookIsGone() throws Exception {
        Book circe = service.create(book("Circe", "Madeline Miller").build());

        mvc.perform(delete("/api/books/{id}", circe.getId())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/books/{id}", circe.getId())).andExpect(status().isNotFound());
    }

    @Test
    void searchSupportsFiltersSortingAndPaging() throws Exception {
        service.create(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).status(ReadingStatus.READ).rating(4).build());
        service.create(book("Circe", "Madeline Miller").status(ReadingStatus.READ).rating(5).build());
        service.create(book("The Hobbit", "J. R. R. Tolkien").status(ReadingStatus.READ).build());
        service.create(book("Klara and the Sun", "Kazuo Ishiguro").genre(Genre.LITERARY_FICTION).build());

        mvc.perform(get("/api/books").param("status", "READ").param("sort", "RATING").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].title").value("Circe"))
                .andExpect(jsonPath("$.content[1].title").value("Dune"))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/api/books").param("q", "ishiguro"))
                .andExpect(jsonPath("$.content[0].title").value("Klara and the Sun"));
    }

    @Test
    void invalidQueryParametersAreRejected() throws Exception {
        mvc.perform(get("/api/books").param("status", "SOMEDAY")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/books").param("size", "1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/books").param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void statsAggregateTheShelf() throws Exception {
        service.create(book("Dune", "Frank Herbert").genre(Genre.SCIENCE_FICTION).status(ReadingStatus.READ)
                .pages(535).rating(4).build());
        service.create(book("Circe", "Madeline Miller").status(ReadingStatus.READ).pages(393).rating(5).build());
        service.create(book("Klara and the Sun", "Kazuo Ishiguro").genre(Genre.LITERARY_FICTION).build());

        mvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(3))
                .andExpect(jsonPath("$.byStatus.READ").value(2))
                .andExpect(jsonPath("$.byStatus.READING").value(0))
                .andExpect(jsonPath("$.byGenre.FANTASY").value(1))
                .andExpect(jsonPath("$.pagesRead").value(928))
                .andExpect(jsonPath("$.averageRating").value(4.5))
                .andExpect(jsonPath("$.finishedThisYear").value(2));
    }

    @Test
    void openApiDocumentDescribesTheApi() throws Exception {
        mvc.perform(get("/api/docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("BookCloud API"))
                .andExpect(jsonPath("$.paths['/api/books/{id}/status'].patch").exists());
    }
}
