package cloud9.bookcloud.web;

import jakarta.validation.Valid;

import cloud9.bookcloud.book.Book;
import cloud9.bookcloud.book.BookInput;
import cloud9.bookcloud.book.BookService;
import cloud9.bookcloud.book.BookSort;
import cloud9.bookcloud.book.DuplicateIsbnException;
import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.ReadingStatus;

import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Server-rendered shelf pages. Every state change follows Post/Redirect/Get. */
@Controller
public class BookController {

    static final int PAGE_SIZE = 24;
    static final String TOAST = "toast";

    private final BookService service;

    public BookController(BookService service) {
        this.service = service;
    }

    /** Blank form fields arrive as {@code null}, so optional values are never stored as "". */
    @InitBinder
    void trimStrings(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ModelAttribute("genres")
    Genre[] genres() {
        return Genre.values();
    }

    @ModelAttribute("statuses")
    ReadingStatus[] statuses() {
        return ReadingStatus.values();
    }

    @GetMapping({"/", "/home"})
    String home() {
        return "redirect:/books";
    }

    @GetMapping("/books")
    String shelf(@RequestParam(required = false) String q,
                 @RequestParam(required = false) String status,
                 @RequestParam(required = false) String genre,
                 @RequestParam(required = false) String sort,
                 @RequestParam(required = false) String page,
                 Model model) {
        ShelfFilters filters = ShelfFilters.parse(q, status, genre, sort, page);
        Page<Book> books = service.search(filters.toSearch(), filters.page(), PAGE_SIZE);
        if (books.isEmpty() && filters.page() > 0 && books.getTotalPages() > 0) {
            return "redirect:" + filters.pageUrl(books.getTotalPages());
        }
        model.addAttribute("filters", filters);
        model.addAttribute("books", books);
        model.addAttribute("stats", service.stats());
        model.addAttribute("sorts", BookSort.values());
        model.addAttribute("defaultSort", BookSort.DEFAULT.getParam());
        return "books/list";
    }

    @GetMapping("/books/{id}")
    String detail(@PathVariable long id, Model model) {
        model.addAttribute("book", service.get(id));
        return "books/detail";
    }

    @GetMapping("/books/new")
    String newBook(@RequestParam(required = false) String status, Model model) {
        BookInput input = new BookInput();
        ReadingStatus.fromParam(status).ifPresent(input::setStatus);
        model.addAttribute("book", input);
        return "books/form";
    }

    @PostMapping("/books")
    String create(@Valid @ModelAttribute("book") BookInput input, BindingResult result,
                  RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "books/form";
        }
        try {
            Book book = service.create(input);
            redirect.addFlashAttribute(TOAST, "“" + book.getTitle() + "” is on your shelf.");
            return "redirect:/books/" + book.getId();
        } catch (DuplicateIsbnException e) {
            result.rejectValue(DuplicateIsbnException.FIELD, "duplicate", e.getMessage());
            return "books/form";
        }
    }

    @GetMapping("/books/{id}/edit")
    String edit(@PathVariable long id, Model model) {
        model.addAttribute("bookId", id);
        model.addAttribute("book", BookInput.from(service.get(id)));
        return "books/form";
    }

    @PostMapping("/books/{id}")
    String update(@PathVariable long id, @Valid @ModelAttribute("book") BookInput input, BindingResult result,
                  Model model, RedirectAttributes redirect) {
        model.addAttribute("bookId", id);
        if (result.hasErrors()) {
            service.get(id); // 404 rather than a form for a book that no longer exists
            return "books/form";
        }
        try {
            Book book = service.update(id, input);
            redirect.addFlashAttribute(TOAST, "Changes to “" + book.getTitle() + "” saved.");
            return "redirect:/books/" + id;
        } catch (DuplicateIsbnException e) {
            result.rejectValue(DuplicateIsbnException.FIELD, "duplicate", e.getMessage());
            return "books/form";
        }
    }

    @PostMapping("/books/{id}/status")
    String changeStatus(@PathVariable long id, @RequestParam String status, RedirectAttributes redirect) {
        ReadingStatus target = ReadingStatus.fromParam(status).orElse(null);
        if (target == null) {
            redirect.addFlashAttribute(TOAST, "That status is not available.");
            return "redirect:/books/" + id;
        }
        Book book = service.changeStatus(id, target);
        redirect.addFlashAttribute(TOAST, "Moved to “" + target.getLabel() + "”.");
        return "redirect:/books/" + book.getId();
    }

    @PostMapping("/books/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes redirect) {
        String title = service.get(id).getTitle();
        service.delete(id);
        redirect.addFlashAttribute(TOAST, "“" + title + "” was removed from your shelf.");
        return "redirect:/books";
    }

    @GetMapping("/insights")
    String insights(Model model) {
        model.addAttribute("stats", service.stats());
        model.addAttribute("reading", service.currentlyReading());
        return "insights";
    }
}
