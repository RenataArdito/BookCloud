package cloud9.bookcloud.book;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Live aggregate figures for the whole shelf. */
public record LibraryStats(
        long totalBooks,
        Map<ReadingStatus, Long> byStatus,
        List<GenreCount> byGenre,
        long pagesRead,
        Double averageRating,
        long finishedThisYear,
        int year) {

    public record StatusCount(ReadingStatus status, long count) {
    }

    public record GenreCount(Genre genre, long count) {
    }

    public LibraryStats {
        EnumMap<ReadingStatus, Long> complete = new EnumMap<>(ReadingStatus.class);
        for (ReadingStatus status : ReadingStatus.values()) {
            complete.put(status, byStatus.getOrDefault(status, 0L));
        }
        byStatus = Map.copyOf(complete);
        byGenre = List.copyOf(byGenre);
    }

    public long count(ReadingStatus status) {
        return byStatus.get(status);
    }

    public long inProgress() {
        return count(ReadingStatus.READING);
    }

    /** Share of the shelf in the given status, 0–100, for proportional bars. */
    public int percentOf(ReadingStatus status) {
        return totalBooks == 0 ? 0 : (int) Math.round(count(status) * 100.0 / totalBooks);
    }

    /** Width of a genre bar relative to the most common genre, 0–100. */
    public int relativeWidth(GenreCount genreCount) {
        long max = byGenre.isEmpty() ? 0 : byGenre.getFirst().count();
        return max == 0 ? 0 : (int) Math.round(genreCount.count() * 100.0 / max);
    }

    public boolean isEmpty() {
        return totalBooks == 0;
    }
}
