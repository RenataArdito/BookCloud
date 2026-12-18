package cloud9.bookcloud.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;

import cloud9.bookcloud.book.BookRepository;
import cloud9.bookcloud.support.PostgresTestSupport;

import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlButton;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlSelect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

/**
 * Drives the real HTML like a visitor would: follows links, fills forms, presses buttons.
 * JavaScript is off on purpose: every flow must work without it (progressive enhancement).
 */
@SpringBootTest
@AutoConfigureMockMvc
class ShelfUiTest extends PostgresTestSupport {

    @Autowired
    WebClient browser;

    @Autowired
    BookRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        browser.getOptions().setJavaScriptEnabled(false);
        browser.getOptions().setCssEnabled(false);
        browser.getOptions().setThrowExceptionOnFailingStatusCode(false);
        browser.getCookieManager().clearCookies();
    }

    @Test
    void aReaderAddsReadsAndRemovesABook() throws IOException {
        HtmlPage shelf = browser.getPage("http://localhost/books");
        assertThat(shelf.asNormalizedText()).contains("Your next chapter starts here.");

        // Add a book from the empty state, first with a mistake.
        HtmlPage form = shelf.getAnchorByText("Add your first book").click();
        HtmlForm bookForm = form.getForms().stream()
                .filter(f -> "post".equalsIgnoreCase(f.getMethodAttribute()))
                .findFirst().orElseThrow();
        bookForm.getInputByName("author").type("Ursula K. Le Guin");
        HtmlPage withErrors = submit(bookForm, "Add to shelf");
        assertThat(withErrors.asNormalizedText()).contains("Please fix 2 fields", "Enter a title.", "Choose a genre.");
        assertThat(withErrors.getElementById("author").getAttribute("value")).isEqualTo("Ursula K. Le Guin");

        // Fix it and save.
        HtmlForm retry = withErrors.getHtmlElementById("title").getEnclosingForm();
        retry.getInputByName("title").type("The Left Hand of Darkness");
        HtmlSelect genre = retry.getSelectByName("genre");
        genre.setSelectedAttribute("SCIENCE_FICTION", true);
        retry.getInputByName("isbn").type("978-0-441-47812-5");
        HtmlPage detail = submit(retry, "Add to shelf");
        assertThat(detail.getTitleText()).isEqualTo("The Left Hand of Darkness · BookCloud");
        assertThat(detail.asNormalizedText()).contains("“The Left Hand of Darkness” is on your shelf.", "by Ursula K. Le Guin");

        // Start reading, then finish it.
        HtmlPage reading = statusButton(detail, "Reading").click();
        assertThat(reading.asNormalizedText()).contains("Moved to “Reading”.");
        HtmlPage finished = statusButton(reading, "Read").click();
        assertThat(finished.asNormalizedText()).contains("Finished on");

        // The shelf shows it under the Read tab and finds it by ISBN.
        HtmlPage readTab = finished.getAnchorByHref("/books").click();
        HtmlPage filtered = ((HtmlAnchor) readTab.getFirstByXPath("//nav[@aria-label='Filter by reading status']/a[starts-with(normalize-space(.), 'Read ')]")).click();
        assertThat(filtered.asNormalizedText()).contains("The Left Hand of Darkness");
        HtmlPage searched = browser.getPage("http://localhost/books?q=9780441478125");
        assertThat(searched.asNormalizedText()).contains("Showing 1–1 of 1");

        // Remove it (without JavaScript the form posts directly).
        HtmlPage book = searched.getAnchorByText("The Left Hand of Darkness").click();
        HtmlPage afterDelete = submit(book.getFirstByXPath("//form[contains(@action, '/delete')]"), "Remove");
        assertThat(afterDelete.asNormalizedText()).contains("was removed from your shelf", "Your next chapter starts here.");
        assertThat(repository.count()).isZero();
    }

    private static HtmlButton statusButton(HtmlPage page, String label) {
        return page.getFirstByXPath("//form[contains(@class, 'segmented')]/button[normalize-space(.)='" + label + "']");
    }

    private static HtmlPage submit(HtmlForm form, String buttonText) throws IOException {
        HtmlButton button = form.getFirstByXPath(".//button[contains(normalize-space(.), '" + buttonText + "')]");
        return button.click();
    }
}
