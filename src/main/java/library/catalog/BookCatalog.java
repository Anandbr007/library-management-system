package library.catalog;

import library.LibraryException;
import library.model.Book;
import library.search.SearchStrategy;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The list of all titles the library knows about, keyed by ISBN. */
public class BookCatalog {

    private final Map<String, Book> booksByIsbn = new LinkedHashMap<>();

    public void add(Book book) {
        if (booksByIsbn.putIfAbsent(book.getIsbn(), book) != null) {
            throw new LibraryException("A book with ISBN " + book.getIsbn() + " already exists");
        }
    }

    public Book require(String isbn) {
        String key = Book.normalizeIsbn(isbn);
        Book book = booksByIsbn.get(key);
        if (book == null) {
            throw new LibraryException("Book not found: " + isbn);
        }
        return book;
    }

    public void remove(String isbn) {
        require(isbn);
        booksByIsbn.remove(Book.normalizeIsbn(isbn));
    }

    /** Returns every book the strategy accepts for the given text. */
    public List<Book> search(SearchStrategy strategy, String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return booksByIsbn.values().stream()
                .filter(book -> strategy.matches(book, text))
                .toList();
    }

    public Collection<Book> all() {
        return Collections.unmodifiableCollection(booksByIsbn.values());
    }
}
