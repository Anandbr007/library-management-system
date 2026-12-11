package library.model;

import java.time.LocalDate;

/** A record that one patron borrowed one copy. It stays in the history after the book comes back. */
public class Loan {

    private final String patronId;
    private final BookCopy copy;
    private final LocalDate borrowedOn;
    private final LocalDate dueOn;
    private LocalDate returnedOn;

    public Loan(String patronId, BookCopy copy, LocalDate borrowedOn, LocalDate dueOn) {
        this.patronId = patronId;
        this.copy = copy;
        this.borrowedOn = borrowedOn;
        this.dueOn = dueOn;
    }

    public void close(LocalDate returnDate) {
        if (returnedOn != null) {
            throw new IllegalStateException("Loan for copy " + copy.getCopyId() + " is already closed");
        }
        returnedOn = returnDate;
    }

    public boolean isOpen() {
        return returnedOn == null;
    }

    /** A loan is overdue if it was returned after the due date, or is still out past it. */
    public boolean isOverdue(LocalDate today) {
        LocalDate end = returnedOn != null ? returnedOn : today;
        return end.isAfter(dueOn);
    }

    public String getPatronId() {
        return patronId;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Book getBook() {
        return copy.getBook();
    }

    public LocalDate getBorrowedOn() {
        return borrowedOn;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }

    @Override
    public String toString() {
        return getBook().getTitle() + " | borrowed " + borrowedOn + " | due " + dueOn
                + (returnedOn == null ? " | still out" : " | returned " + returnedOn);
    }
}
