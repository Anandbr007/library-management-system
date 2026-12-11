package library.reservation;

import library.model.BookCopy;
import library.model.Patron;
import library.model.Reservation;

import java.util.Map;
import java.util.logging.Logger;

/** Observer: drops a "ready for pickup" message into the patron's inbox. */
public class PatronNotifier implements AvailabilityListener {

    private static final Logger LOG = Logger.getLogger(PatronNotifier.class.getName());

    private final Map<String, Patron> patrons;

    public PatronNotifier(Map<String, Patron> patrons) {
        this.patrons = patrons;
    }

    @Override
    public void onBookAvailable(Reservation reservation, BookCopy copy) {
        Patron patron = patrons.get(reservation.getPatronId());
        if (patron == null) {
            LOG.warning(() -> "Cannot notify unknown patron " + reservation.getPatronId());
            return;
        }
        String message = String.format("\"%s\" is ready for pickup at %s (copy %s).",
                copy.getBook().getTitle(), copy.getBranchId(), copy.getCopyId());
        patron.addNotification(message);
        LOG.info(() -> "Notified " + patron.getId() + ": " + message);
    }
}
