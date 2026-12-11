package library.model;

import java.time.Year;
import java.util.Objects;

/**
 * Catalog details for one title. Physical copies are tracked separately as {@link BookCopy}.
 * Two books are equal when their ISBNs match.
 */
public final class Book {

    private static final int FIRST_PRINTED_YEAR = 1450;

    private final String isbn;
    private String title;
    private String author;
    private int publicationYear;
    private String genre;

    public Book(String isbn, String title, String author, int publicationYear, String genre) {
        this.isbn = normalizeIsbn(Validation.requireText(isbn, "ISBN"));
        update(title, author, publicationYear, genre);
    }

    /** Changes the details of the book. The ISBN stays the same because it identifies the book. */
    public void update(String title, String author, int publicationYear, String genre) {
        if (publicationYear < FIRST_PRINTED_YEAR || publicationYear > Year.now().getValue() + 1) {
            throw new IllegalArgumentException("Publication year is not valid: " + publicationYear);
        }
        this.title = Validation.requireText(title, "Title");
        this.author = Validation.requireText(author, "Author");
        this.publicationYear = publicationYear;
        this.genre = Validation.requireText(genre, "Genre");
    }

    /** Removes dashes and spaces and uppercases the ISBN so lookups always match. */
    public static String normalizeIsbn(String isbn) {
        return isbn.replace("-", "").replace(" ", "").toUpperCase();
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public String getGenre() {
        return genre;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Book that)) {
            return false;
        }
        return isbn.equals(that.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return String.format("%s by %s (%d) [%s]", title, author, publicationYear, isbn);
    }
}
