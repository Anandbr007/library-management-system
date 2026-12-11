package library.model;

/** How many copies of one title a branch has in each state. */
public record Availability(String branchId, int available, int borrowed, int onHold) {
}
