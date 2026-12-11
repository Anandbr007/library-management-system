package library;

import library.catalog.BookCatalog;
import library.catalog.BookCopyFactory;
import library.lending.DefaultLoanPolicy;
import library.lending.LendingService;
import library.lending.LoanPolicy;
import library.model.Availability;
import library.model.Book;
import library.model.BookCopy;
import library.model.Branch;
import library.model.CopyStatus;
import library.model.Loan;
import library.model.Patron;
import library.model.Reservation;
import library.recommendation.HistoryBasedRecommendation;
import library.recommendation.RecommendationStrategy;
import library.reservation.AvailabilityListener;
import library.reservation.PatronNotifier;
import library.reservation.ReservationService;
import library.search.SearchStrategy;
import library.transfer.TransferService;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The front door for librarians. It owns the catalog, branches and patrons,
 * and passes each job to the service that handles it.
 */
public class Library {

    private static final Logger LOG = Logger.getLogger(Library.class.getName());

    private final BookCatalog catalog = new BookCatalog();
    private final BookCopyFactory copyFactory = new BookCopyFactory();
    private final Map<String, Patron> patrons = new LinkedHashMap<>();
    private final Map<String, Branch> branches = new LinkedHashMap<>();
    private final RecommendationStrategy recommender;
    private final ReservationService reservations;
    private final LendingService lending;
    private final TransferService transfers;

    public Library() {
        this(Clock.systemDefaultZone(), new DefaultLoanPolicy(), new HistoryBasedRecommendation());
    }

    public Library(Clock clock, LoanPolicy loanPolicy, RecommendationStrategy recommender) {
        this.recommender = recommender;
        this.reservations = new ReservationService(patrons, branches, clock);
        this.reservations.subscribe(new PatronNotifier(patrons));
        this.lending = new LendingService(patrons, branches, reservations, loanPolicy, clock);
        this.transfers = new TransferService(branches, reservations);
    }

    // ---- Books -------------------------------------------------------------

    public Book addBook(String isbn, String title, String author, int publicationYear, String genre) {
        Book book = new Book(isbn, title, author, publicationYear, genre);
        catalog.add(book);
        LOG.info(() -> "Book added: " + book);
        return book;
    }

    public void updateBook(String isbn, String title, String author, int publicationYear, String genre) {
        catalog.require(isbn).update(title, author, publicationYear, genre);
        LOG.info(() -> "Book updated: " + isbn);
    }

    public void removeBook(String isbn) {
        Book book = catalog.require(isbn);
        boolean hasCopies = branches.values().stream().anyMatch(branch -> branch.hasCopies(book.getIsbn()));
        if (hasCopies) {
            throw new LibraryException("Remove all copies of \"" + book.getTitle() + "\" before removing the book");
        }
        catalog.remove(isbn);
        LOG.info(() -> "Book removed: " + isbn);
    }

    public List<Book> search(SearchStrategy strategy, String text) {
        return catalog.search(strategy, text);
    }

    // ---- Branches and copies -------------------------------------------------

    public Branch addBranch(String id, String name) {
        if (branches.containsKey(id)) {
            throw new LibraryException("Branch already exists: " + id);
        }
        Branch branch = new Branch(id, name);
        branches.put(id, branch);
        LOG.info(() -> "Branch added: " + branch);
        return branch;
    }

    /** Adds physical copies of a book to a branch. Any waiting reservation gets the first one. */
    public List<BookCopy> addCopies(String isbn, String branchId, int count) {
        if (count <= 0) {
            throw new IllegalArgumentException("Number of copies must be positive");
        }
        Book book = catalog.require(isbn);
        Branch branch = Lookup.require(branches, branchId, "Branch");

        List<BookCopy> created = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            BookCopy copy = copyFactory.create(book, branchId);
            branch.addCopy(copy);
            created.add(copy);
            reservations.offerCopy(copy);
        }
        LOG.info(() -> "Added " + count + (count == 1 ? " copy" : " copies") + " of " + book.getTitle() + " at " + branchId);
        return created;
    }

    public void removeCopy(String branchId, String copyId) {
        Branch branch = Lookup.require(branches, branchId, "Branch");
        BookCopy copy = branch.getCopy(copyId);
        if (copy.getStatus() != CopyStatus.AVAILABLE) {
            throw new LibraryException("Only copies that are on the shelf can be removed");
        }
        branch.removeCopy(copyId);
        LOG.info(() -> "Copy removed: " + copyId);
    }

    /** Shows how many copies of a book each branch has available, borrowed or on hold. */
    public List<Availability> availability(String isbn) {
        String key = Book.normalizeIsbn(catalog.require(isbn).getIsbn());
        return branches.values().stream()
                .filter(branch -> branch.hasCopies(key))
                .map(branch -> new Availability(
                        branch.getId(),
                        branch.countByStatus(key, CopyStatus.AVAILABLE),
                        branch.countByStatus(key, CopyStatus.BORROWED),
                        branch.countByStatus(key, CopyStatus.ON_HOLD)))
                .toList();
    }

    // ---- Patrons -------------------------------------------------------------

    public Patron addPatron(String id, String name, String email) {
        if (patrons.containsKey(id)) {
            throw new LibraryException("Patron already exists: " + id);
        }
        Patron patron = new Patron(id, name, email);
        patrons.put(id, patron);
        LOG.info(() -> "Patron added: " + patron);
        return patron;
    }

    public void updatePatron(String id, String name, String email) {
        patron(id).update(name, email);
        LOG.info(() -> "Patron updated: " + id);
    }

    public void addPreferredGenre(String patronId, String genre) {
        patron(patronId).addPreferredGenre(genre);
    }

    public Patron patron(String id) {
        return Lookup.require(patrons, id, "Patron");
    }

    public List<Loan> borrowingHistory(String patronId) {
        return patron(patronId).getBorrowHistory();
    }

    // ---- Lending, reservations and transfers ------------------------------------

    public Loan checkout(String patronId, String isbn, String branchId) {
        return lending.checkout(patronId, Book.normalizeIsbn(isbn), branchId);
    }

    public Loan returnBook(String copyId) {
        return lending.returnCopy(copyId);
    }

    public Reservation reserve(String patronId, String isbn, String branchId) {
        return reservations.reserve(patronId, Book.normalizeIsbn(isbn), branchId);
    }

    public void subscribeToAvailability(AvailabilityListener listener) {
        reservations.subscribe(listener);
    }

    public void startTransfer(String copyId, String fromBranchId, String toBranchId) {
        transfers.startTransfer(copyId, fromBranchId, toBranchId);
    }

    public void completeTransfer(String copyId) {
        transfers.completeTransfer(copyId);
    }

    // ---- Recommendations -------------------------------------------------------

    public List<Book> recommend(String patronId, int limit) {
        return recommender.recommend(patron(patronId), catalog.all(), limit);
    }
}
