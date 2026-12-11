package library.reservation;

import library.Lookup;
import library.LibraryException;
import library.model.Branch;
import library.model.BookCopy;
import library.model.Patron;
import library.model.Reservation;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.logging.Logger;

/**
 * Observer pattern (subject): keeps one first-come-first-served line per book per branch.
 * When a copy comes back, it is set aside for the next patron and every listener is told.
 */
public class ReservationService {

    private static final Logger LOG = Logger.getLogger(ReservationService.class.getName());

    private final Map<String, Patron> patrons;
    private final Map<String, Branch> branches;
    private final Clock clock;
    private final Map<String, Queue<Reservation>> waitingLines = new HashMap<>();
    private final List<Reservation> awaitingPickup = new ArrayList<>();
    private final List<AvailabilityListener> listeners = new ArrayList<>();

    public ReservationService(Map<String, Patron> patrons, Map<String, Branch> branches, Clock clock) {
        this.patrons = patrons;
        this.branches = branches;
        this.clock = clock;
    }

    public void subscribe(AvailabilityListener listener) {
        listeners.add(listener);
    }

    public Reservation reserve(String patronId, String isbn, String branchId) {
        Lookup.require(patrons, patronId, "Patron");
        Branch branch = Lookup.require(branches, branchId, "Branch");

        if (!branch.hasCopies(isbn)) {
            throw new LibraryException("This branch has no copies of that book to reserve");
        }
        if (branch.findAvailable(isbn).isPresent()) {
            throw new LibraryException("A copy is on the shelf right now, so check it out instead");
        }

        Queue<Reservation> line = waitingLines.computeIfAbsent(lineKey(isbn, branchId), key -> new ArrayDeque<>());
        if (line.stream().anyMatch(existing -> existing.getPatronId().equals(patronId))) {
            throw new LibraryException(patronId + " is already waiting for this book");
        }

        Reservation reservation = new Reservation(patronId, isbn, branchId, LocalDateTime.now(clock));
        line.add(reservation);
        LOG.info(() -> "Reservation added: " + patronId + " waits for " + isbn + " at " + branchId
                + " (position " + line.size() + ")");
        return reservation;
    }

    /**
     * Called whenever a copy becomes available at a branch. If someone is waiting, the copy is
     * put on hold for them and all listeners are notified.
     */
    public boolean offerCopy(BookCopy copy) {
        Queue<Reservation> line = waitingLines.get(lineKey(copy.getBook().getIsbn(), copy.getBranchId()));
        if (line == null || line.isEmpty()) {
            return false;
        }

        Reservation next = line.poll();
        copy.placeOnHold();
        next.assignCopy(copy);
        awaitingPickup.add(next);
        LOG.info(() -> "Copy " + copy.getCopyId() + " held for " + next.getPatronId());

        for (AvailabilityListener listener : listeners) {
            listener.onBookAvailable(next, copy);
        }
        return true;
    }

    /** Hands over the copy held for this patron, if there is one, and closes the reservation. */
    public Optional<BookCopy> claimHeldCopy(String patronId, String isbn, String branchId) {
        Optional<Reservation> match = awaitingPickup.stream()
                .filter(r -> r.getPatronId().equals(patronId)
                        && r.getIsbn().equals(isbn)
                        && r.getBranchId().equals(branchId))
                .findFirst();
        match.ifPresent(awaitingPickup::remove);
        return match.map(Reservation::getHeldCopy);
    }

    public int waitingCount(String isbn, String branchId) {
        Queue<Reservation> line = waitingLines.get(lineKey(isbn, branchId));
        return line == null ? 0 : line.size();
    }

    private static String lineKey(String isbn, String branchId) {
        return isbn + "@" + branchId;
    }
}
