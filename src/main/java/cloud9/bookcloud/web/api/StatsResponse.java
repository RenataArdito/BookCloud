package cloud9.bookcloud.web.api;

import java.util.LinkedHashMap;
import java.util.Map;

import cloud9.bookcloud.book.Genre;
import cloud9.bookcloud.book.LibraryStats;
import cloud9.bookcloud.book.ReadingStatus;

/** Shelf statistics as exposed by {@code GET /api/stats} (also consumed by the report Lambda). */
public record StatsResponse(
        long totalBooks,
        Map<ReadingStatus, Long> byStatus,
        Map<Genre, Long> byGenre,
        long pagesRead,
        Double averageRating,
        int year,
        long finishedThisYear) {

    static StatsResponse of(LibraryStats stats) {
        Map<ReadingStatus, Long> byStatus = new LinkedHashMap<>();
        for (ReadingStatus status : ReadingStatus.values()) {
            byStatus.put(status, stats.count(status));
        }
        Map<Genre, Long> byGenre = new LinkedHashMap<>();
        stats.byGenre().forEach(g -> byGenre.put(g.genre(), g.count()));
        Double average = stats.averageRating() == null ? null : Math.round(stats.averageRating() * 100) / 100.0;
        return new StatsResponse(stats.totalBooks(), byStatus, byGenre, stats.pagesRead(), average,
                stats.year(), stats.finishedThisYear());
    }
}
