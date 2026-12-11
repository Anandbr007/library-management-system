package library.model;

import java.time.LocalDateTime;

/** A patron's place in the line for a book that is currently checked out at a branch. */
public class Reservation {

    private final String patronId;
    private final String isbn;
    private final String branchId;
    private final LocalDateTime createdAt;
    private BookCopy heldCopy;

    public Reservation(String patronId, String isbn, String branchId, LocalDateTime createdAt) {
        this.patronId = patronId;
        this.isbn = isbn;
        this.branchId = branchId;
        this.createdAt = createdAt;
    }

    public void assignCopy(BookCopy copy) {
        this.heldCopy = copy;
    }

    public String getPatronId() {
        return patronId;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getBranchId() {
        return branchId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** The copy set aside for this patron, or null while they are still waiting. */
    public BookCopy getHeldCopy() {
        return heldCopy;
    }
}
