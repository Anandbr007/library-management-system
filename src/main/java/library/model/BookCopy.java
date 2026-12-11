package library.model;

/**
 * One physical copy of a book. It can only move between statuses in the order the library allows,
 * for example it cannot be lent out while it is already borrowed.
 */
public class BookCopy {

    private final String copyId;
    private final Book book;
    private String branchId;
    private CopyStatus status = CopyStatus.AVAILABLE;

    public BookCopy(String copyId, Book book, String branchId) {
        this.copyId = copyId;
        this.book = book;
        this.branchId = branchId;
    }

    public void markBorrowed() {
        requireStatus("borrow", CopyStatus.AVAILABLE, CopyStatus.ON_HOLD);
        status = CopyStatus.BORROWED;
    }

    public void markReturned() {
        requireStatus("return", CopyStatus.BORROWED);
        status = CopyStatus.AVAILABLE;
    }

    public void placeOnHold() {
        requireStatus("hold", CopyStatus.AVAILABLE);
        status = CopyStatus.ON_HOLD;
    }

    public void startTransfer() {
        requireStatus("transfer", CopyStatus.AVAILABLE);
        status = CopyStatus.IN_TRANSIT;
    }

    public void arriveAt(String newBranchId) {
        requireStatus("receive", CopyStatus.IN_TRANSIT);
        branchId = newBranchId;
        status = CopyStatus.AVAILABLE;
    }

    private void requireStatus(String action, CopyStatus... allowed) {
        for (CopyStatus allowedStatus : allowed) {
            if (status == allowedStatus) {
                return;
            }
        }
        throw new IllegalStateException(
                "Cannot " + action + " copy " + copyId + " while it is " + status);
    }

    public String getCopyId() {
        return copyId;
    }

    public Book getBook() {
        return book;
    }

    public String getBranchId() {
        return branchId;
    }

    public CopyStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return copyId + " (" + book.getTitle() + ", " + branchId + ", " + status + ")";
    }
}
