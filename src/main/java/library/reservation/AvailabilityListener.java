package library.reservation;

import library.model.BookCopy;
import library.model.Reservation;

/** Observer pattern: anything that wants to hear when a reserved book is ready for pickup. */
@FunctionalInterface
public interface AvailabilityListener {

    void onBookAvailable(Reservation reservation, BookCopy copy);
}
