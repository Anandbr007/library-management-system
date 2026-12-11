package library;

/** Thrown when a library rule is broken, such as checking out a book with no copies left. */
public class LibraryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }
}
