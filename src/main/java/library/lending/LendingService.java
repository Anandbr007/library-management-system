package library.lending;

import library.Lookup;
import library.LibraryException;
import library.model.Branch;
import library.model.BookCopy;
import library.model.Loan;
import library.model.Patron;
import library.reservation.ReservationService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/** Handles checking books out and bringing them back. */
public class LendingService {

    private static final Logger LOG = Logger.getLogger(LendingService.class.getName());

    private final Map<String, Patron> patrons;
    private final Map<String, Branch> branches;
    private final ReservationService reservations;
    private final LoanPolicy policy;
    private final Clock clock;
    private final Map<String, Loan> openLoansByCopyId = new HashMap<>();

    public LendingService(Map<String, Patron> patrons, Map<String, Branch> branches,
                          ReservationService reservations, LoanPolicy policy, Clock clock) {
        this.patrons = patrons;
        this.branches = branches;
        this.reservations = reservations;
        this.policy = policy;
        this.clock = clock;
    }

    public Loan checkout(String patronId, String isbn, String branchId) {
        Patron patron = Lookup.require(patrons, patronId, "Patron");
        Branch branch = Lookup.require(branches, branchId, "Branch");

        if (patron.activeLoanCount() >= policy.maxActiveLoans()) {
            LOG.warning(() -> "Checkout refused for " + patronId + ": loan limit reached");
            throw new LibraryException(patron.getName() + " already has the maximum of "
                    + policy.maxActiveLoans() + " books");
        }

        // A copy held for this patron's reservation comes first, then any copy on the shelf.
        BookCopy copy = reservations.claimHeldCopy(patronId, isbn, branchId)
                .or(() -> branch.findAvailable(isbn))
                .orElseThrow(() -> new LibraryException("No copies of this book are available at "
                        + branch.getName() + ". You can reserve one instead."));

        copy.markBorrowed();
        LocalDate today = LocalDate.now(clock);
        Loan loan = new Loan(patronId, copy, today, policy.dueDate(today));
        openLoansByCopyId.put(copy.getCopyId(), loan);
        patron.recordLoan(loan);

        LOG.info(() -> "Checked out " + copy.getCopyId() + " to " + patronId + ", due " + loan.getDueOn());
        return loan;
    }

    public Loan returnCopy(String copyId) {
        Loan loan = openLoansByCopyId.remove(copyId);
        if (loan == null) {
            throw new LibraryException("Copy " + copyId + " is not on loan");
        }

        LocalDate today = LocalDate.now(clock);
        loan.close(today);
        BookCopy copy = loan.getCopy();
        copy.markReturned();

        if (loan.isOverdue(today)) {
            LOG.warning(() -> "Copy " + copyId + " came back late from patron " + loan.getPatronId());
        }
        LOG.info(() -> "Returned " + copyId + " from " + loan.getPatronId());

        // If someone is waiting for this book, the copy goes straight to them.
        reservations.offerCopy(copy);
        return loan;
    }
}
