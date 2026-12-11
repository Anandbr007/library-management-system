package library.transfer;

import library.Lookup;
import library.LibraryException;
import library.model.Branch;
import library.model.BookCopy;
import library.reservation.ReservationService;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Moves copies between branches in two steps: the copy leaves the sending branch,
 * then it is received by the destination branch once it arrives.
 */
public class TransferService {

    private static final Logger LOG = Logger.getLogger(TransferService.class.getName());

    private final Map<String, Branch> branches;
    private final ReservationService reservations;
    private final Map<String, Shipment> shipmentsByCopyId = new HashMap<>();

    private record Shipment(BookCopy copy, String toBranchId) {
    }

    public TransferService(Map<String, Branch> branches, ReservationService reservations) {
        this.branches = branches;
        this.reservations = reservations;
    }

    public void startTransfer(String copyId, String fromBranchId, String toBranchId) {
        if (fromBranchId.equals(toBranchId)) {
            throw new LibraryException("Source and destination branch are the same");
        }
        Branch from = Lookup.require(branches, fromBranchId, "Branch");
        Lookup.require(branches, toBranchId, "Branch");

        BookCopy copy = from.getCopy(copyId);
        copy.startTransfer();
        from.removeCopy(copyId);
        shipmentsByCopyId.put(copyId, new Shipment(copy, toBranchId));
        LOG.info(() -> "Transfer started: " + copyId + " from " + fromBranchId + " to " + toBranchId);
    }

    public void completeTransfer(String copyId) {
        Shipment shipment = shipmentsByCopyId.remove(copyId);
        if (shipment == null) {
            throw new LibraryException("Copy " + copyId + " is not in transit");
        }
        Branch destination = branches.get(shipment.toBranchId());
        BookCopy copy = shipment.copy();
        copy.arriveAt(destination.getId());
        destination.addCopy(copy);
        LOG.info(() -> "Transfer completed: " + copyId + " arrived at " + destination.getId());

        reservations.offerCopy(copy);
    }
}
