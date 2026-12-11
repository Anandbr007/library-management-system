package library.model;

import library.LibraryException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** One library building. It keeps its own inventory of copies, grouped by ISBN. */
public class Branch {

    private final String id;
    private final String name;
    private final Map<String, List<BookCopy>> copiesByIsbn = new LinkedHashMap<>();

    public Branch(String id, String name) {
        this.id = Validation.requireText(id, "Branch ID");
        this.name = Validation.requireText(name, "Branch name");
    }

    public void addCopy(BookCopy copy) {
        copiesByIsbn.computeIfAbsent(copy.getBook().getIsbn(), isbn -> new ArrayList<>()).add(copy);
    }

    public BookCopy getCopy(String copyId) {
        return allCopies().stream()
                .filter(copy -> copy.getCopyId().equals(copyId))
                .findFirst()
                .orElseThrow(() -> new LibraryException("Copy " + copyId + " is not at branch " + id));
    }

    public BookCopy removeCopy(String copyId) {
        BookCopy copy = getCopy(copyId);
        String isbn = copy.getBook().getIsbn();
        List<BookCopy> copies = copiesByIsbn.get(isbn);
        copies.remove(copy);
        if (copies.isEmpty()) {
            copiesByIsbn.remove(isbn);
        }
        return copy;
    }

    public Optional<BookCopy> findAvailable(String isbn) {
        return copiesOf(isbn).stream()
                .filter(copy -> copy.getStatus() == CopyStatus.AVAILABLE)
                .findFirst();
    }

    public int countByStatus(String isbn, CopyStatus status) {
        return (int) copiesOf(isbn).stream()
                .filter(copy -> copy.getStatus() == status)
                .count();
    }

    public boolean hasCopies(String isbn) {
        return !copiesOf(isbn).isEmpty();
    }

    public List<BookCopy> copiesOf(String isbn) {
        return List.copyOf(copiesByIsbn.getOrDefault(isbn, List.of()));
    }

    private List<BookCopy> allCopies() {
        return copiesByIsbn.values().stream().flatMap(List::stream).toList();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
