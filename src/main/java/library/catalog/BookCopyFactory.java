package library.catalog;

import library.model.Book;
import library.model.BookCopy;

import java.util.HashMap;
import java.util.Map;

/**
 * Factory pattern: the only place that creates physical copies.
 * Each copy gets a readable ID such as 9780441013593-001.
 */
public class BookCopyFactory {

    private final Map<String, Integer> copiesCreatedByIsbn = new HashMap<>();

    public BookCopy create(Book book, String branchId) {
        int number = copiesCreatedByIsbn.merge(book.getIsbn(), 1, Integer::sum);
        String copyId = String.format("%s-%03d", book.getIsbn(), number);
        return new BookCopy(copyId, book, branchId);
    }
}
