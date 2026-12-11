package library.search;

import library.model.Book;

/**
 * Strategy pattern: each way of searching the catalog is its own rule.
 * Pick one with {@code SearchStrategy.byTitle()}, {@code byAuthor()} or {@code byIsbn()}.
 */
@FunctionalInterface
public interface SearchStrategy {

    boolean matches(Book book, String text);

    static SearchStrategy byTitle() {
        return (book, text) -> containsIgnoreCase(book.getTitle(), text);
    }

    static SearchStrategy byAuthor() {
        return (book, text) -> containsIgnoreCase(book.getAuthor(), text);
    }

    static SearchStrategy byIsbn() {
        return (book, text) -> book.getIsbn().equals(Book.normalizeIsbn(text));
    }

    private static boolean containsIgnoreCase(String field, String text) {
        return field.toLowerCase().contains(text.trim().toLowerCase());
    }
}
