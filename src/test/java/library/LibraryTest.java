package library;

import library.lending.DefaultLoanPolicy;
import library.model.Availability;
import library.model.Book;
import library.model.BookCopy;
import library.model.Loan;
import library.recommendation.HistoryBasedRecommendation;
import library.search.SearchStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryTest {

    private static final String DUNE = "978-0441013593";
    private static final String HOBBIT = "978-0547928227";
    private static final String FOUNDATION = "978-0553293357";

    private Library library;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-10T10:00:00Z"), ZoneOffset.UTC);
        library = new Library(clock, new DefaultLoanPolicy(), new HistoryBasedRecommendation());

        library.addBranch("MAIN", "Main Branch");
        library.addBranch("EAST", "East Branch");
        library.addBook(DUNE, "Dune", "Frank Herbert", 1965, "Science Fiction");
        library.addBook(HOBBIT, "The Hobbit", "J.R.R. Tolkien", 1937, "Fantasy");
        library.addCopies(DUNE, "MAIN", 1);
        library.addCopies(HOBBIT, "MAIN", 1);

        library.addPatron("P1", "Asha Rao", "asha@example.com");
        library.addPatron("P2", "Ben Ortiz", "ben@example.com");
        library.addPatron("P3", "Chen Wei", "chen@example.com");
    }

    @Test
    void searchFindsBooksByTitleAuthorAndIsbn() {
        assertEquals("Dune", library.search(SearchStrategy.byTitle(), "dune").get(0).getTitle());
        assertEquals("Dune", library.search(SearchStrategy.byAuthor(), "herbert").get(0).getTitle());
        assertEquals("Dune", library.search(SearchStrategy.byIsbn(), "9780441013593").get(0).getTitle());
    }

    @Test
    void checkoutAndReturnUpdateAvailability() {
        Loan loan = library.checkout("P1", DUNE, "MAIN");

        Availability before = library.availability(DUNE).get(0);
        assertEquals(0, before.available());
        assertEquals(1, before.borrowed());

        library.returnBook(loan.getCopy().getCopyId());

        assertEquals(1, library.availability(DUNE).get(0).available());
    }

    @Test
    void cannotCheckOutWhenNoCopiesAreLeft() {
        library.checkout("P1", DUNE, "MAIN");

        assertThrows(LibraryException.class, () -> library.checkout("P2", DUNE, "MAIN"));
    }

    @Test
    void patronCannotExceedLoanLimit() {
        library.addCopies(DUNE, "MAIN", 5);
        for (int i = 0; i < 5; i++) {
            library.checkout("P1", DUNE, "MAIN");
        }

        assertThrows(LibraryException.class, () -> library.checkout("P1", HOBBIT, "MAIN"));
    }

    @Test
    void cannotReserveABookThatIsOnTheShelf() {
        assertThrows(LibraryException.class, () -> library.reserve("P2", DUNE, "MAIN"));
    }

    @Test
    void returnedCopyIsHeldForWaitingPatronAndNotifiesThem() {
        Loan loan = library.checkout("P1", DUNE, "MAIN");
        library.reserve("P2", DUNE, "MAIN");

        library.returnBook(loan.getCopy().getCopyId());

        assertEquals(1, library.patron("P2").getNotifications().size());
        assertThrows(LibraryException.class, () -> library.checkout("P3", DUNE, "MAIN"),
                "A held copy must not go to someone else");

        Loan collected = library.checkout("P2", DUNE, "MAIN");
        assertEquals(loan.getCopy().getCopyId(), collected.getCopy().getCopyId());
    }

    @Test
    void transferMovesCopyToAnotherBranch() {
        library.addBook(FOUNDATION, "Foundation", "Isaac Asimov", 1951, "Science Fiction");
        BookCopy copy = library.addCopies(FOUNDATION, "MAIN", 1).get(0);

        library.startTransfer(copy.getCopyId(), "MAIN", "EAST");
        assertTrue(library.availability(FOUNDATION).stream().noneMatch(a -> a.branchId().equals("EAST")));

        library.completeTransfer(copy.getCopyId());
        Availability east = library.availability(FOUNDATION).stream()
                .filter(a -> a.branchId().equals("EAST"))
                .findFirst()
                .orElseThrow();
        assertEquals(1, east.available());
    }

    @Test
    void cannotRemoveBookWhileCopiesExist() {
        assertThrows(LibraryException.class, () -> library.removeBook(DUNE));
    }

    @Test
    void recommendsUnreadBooksMatchingHistory() {
        library.addBook(FOUNDATION, "Foundation", "Isaac Asimov", 1951, "Science Fiction");
        Loan loan = library.checkout("P1", DUNE, "MAIN");
        library.returnBook(loan.getCopy().getCopyId());

        List<Book> picks = library.recommend("P1", 5);

        assertEquals(List.of("Foundation"), picks.stream().map(Book::getTitle).toList());
        assertFalse(picks.stream().anyMatch(book -> book.getIsbn().equals(DUNE)));
    }
}
