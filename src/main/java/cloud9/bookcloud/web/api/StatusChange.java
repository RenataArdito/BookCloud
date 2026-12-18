package cloud9.bookcloud.web.api;

import jakarta.validation.constraints.NotNull;

import cloud9.bookcloud.book.ReadingStatus;

/** Body of {@code PATCH /api/books/{id}/status}. */
public record StatusChange(@NotNull(message = "Choose a reading status.") ReadingStatus status) {
}
