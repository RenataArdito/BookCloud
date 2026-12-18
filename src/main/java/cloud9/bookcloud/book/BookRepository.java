package cloud9.bookcloud.book;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    long countByStatusAndFinishedOnGreaterThanEqual(ReadingStatus status, LocalDate from);

    List<Book> findTop6ByStatusOrderByUpdatedAtDesc(ReadingStatus status);

    @Query("select new cloud9.bookcloud.book.LibraryStats$StatusCount(b.status, count(b)) "
            + "from Book b group by b.status")
    List<LibraryStats.StatusCount> countByStatus();

    @Query("select new cloud9.bookcloud.book.LibraryStats$GenreCount(b.genre, count(b)) "
            + "from Book b group by b.genre order by count(b) desc, b.genre")
    List<LibraryStats.GenreCount> countByGenre();

    @Query("select coalesce(sum(b.pages), 0) from Book b where b.status = :status")
    long sumPagesByStatus(@Param("status") ReadingStatus status);

    @Query("select avg(b.rating) from Book b where b.rating is not null")
    Double averageRating();
}
