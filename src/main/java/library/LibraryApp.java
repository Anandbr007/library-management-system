package library;

import library.model.Availability;
import library.model.Book;
import library.model.BookCopy;
import library.model.Loan;
import library.search.SearchStrategy;

import java.util.List;

/** A short walk-through of the system. Run it with: java -jar target/library-management-system-1.0.0.jar */
public class LibraryApp {

    public static void main(String[] args) {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tT %4$-7s %5$s%n");

        Library library = new Library();

        System.out.println("== Setting up branches and books ==");
        library.addBranch("MAIN", "Main Branch");
        library.addBranch("EAST", "East Branch");

        String dune = "978-0441013593";
        String hobbit = "978-0547928227";
        library.addBook(dune, "Dune", "Frank Herbert", 1965, "Science Fiction");
        library.addBook(hobbit, "The Hobbit", "J.R.R. Tolkien", 1937, "Fantasy");
        library.addBook("978-0553293357", "Foundation", "Isaac Asimov", 1951, "Science Fiction");

        library.addCopies(dune, "MAIN", 2);
        List<BookCopy> hobbitCopies = library.addCopies(hobbit, "MAIN", 1);
        library.addCopies("978-0553293357", "MAIN", 1);

        library.addPatron("P1", "Asha Rao", "asha@example.com");
        library.addPatron("P2", "Ben Ortiz", "ben@example.com");
        library.addPatron("P3", "Chen Wei", "chen@example.com");
        library.addPreferredGenre("P1", "Fantasy");

        System.out.println("\n== Checkouts and a reservation ==");
        Loan asha = library.checkout("P1", dune, "MAIN");
        Loan ben = library.checkout("P2", dune, "MAIN");
        library.reserve("P3", dune, "MAIN");
        System.out.println("Asha borrowed: " + asha);
        System.out.println("Ben borrowed:  " + ben);
        printAvailability(library, dune);

        System.out.println("\n== Asha returns her copy ==");
        library.returnBook(asha.getCopy().getCopyId());
        System.out.println("Chen's inbox: " + library.patron("P3").getNotifications());
        Loan chen = library.checkout("P3", dune, "MAIN");
        System.out.println("Chen collected the held copy: " + chen);

        System.out.println("\n== Transfer a copy to the East Branch ==");
        String transferCopy = hobbitCopies.get(0).getCopyId();
        library.startTransfer(transferCopy, "MAIN", "EAST");
        library.completeTransfer(transferCopy);
        printAvailability(library, hobbit);

        System.out.println("\n== Search ==");
        printBooks("Title contains 'dune'", library.search(SearchStrategy.byTitle(), "dune"));
        printBooks("Author contains 'tolkien'", library.search(SearchStrategy.byAuthor(), "tolkien"));
        printBooks("ISBN 978-0553293357", library.search(SearchStrategy.byIsbn(), "978-0553293357"));

        System.out.println("\n== Recommendations for Asha ==");
        library.returnBook(ben.getCopy().getCopyId());
        library.returnBook(chen.getCopy().getCopyId());
        library.checkout("P1", dune, "MAIN");
        printBooks("Picks for Asha", library.recommend("P1", 3));
    }

    private static void printAvailability(Library library, String isbn) {
        for (Availability row : library.availability(isbn)) {
            System.out.printf("  %s: %d available, %d borrowed, %d on hold%n",
                    row.branchId(), row.available(), row.borrowed(), row.onHold());
        }
    }

    private static void printBooks(String title, List<Book> books) {
        System.out.println(title + ":");
        books.forEach(book -> System.out.println("  - " + book));
    }
}
