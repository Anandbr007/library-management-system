package library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** A library member: contact details, favourite genres, borrowing history and inbox. */
public final class Patron {

    private final String id;
    private String name;
    private String email;
    private final Set<String> preferredGenres = new LinkedHashSet<>();
    private final List<Loan> borrowHistory = new ArrayList<>();
    private final List<String> notifications = new ArrayList<>();

    public Patron(String id, String name, String email) {
        this.id = Validation.requireText(id, "Patron ID");
        update(name, email);
    }

    public void update(String name, String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email is not valid: " + email);
        }
        this.name = Validation.requireText(name, "Name");
        this.email = email.trim();
    }

    public void addPreferredGenre(String genre) {
        preferredGenres.add(Validation.requireText(genre, "Genre"));
    }

    public void recordLoan(Loan loan) {
        borrowHistory.add(loan);
    }

    public int activeLoanCount() {
        return (int) borrowHistory.stream().filter(Loan::isOpen).count();
    }

    public List<Loan> getActiveLoans() {
        return borrowHistory.stream().filter(Loan::isOpen).toList();
    }

    public List<Loan> getBorrowHistory() {
        return Collections.unmodifiableList(borrowHistory);
    }

    public void addNotification(String message) {
        notifications.add(message);
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Set<String> getPreferredGenres() {
        return Collections.unmodifiableSet(preferredGenres);
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
