package library;

import java.util.Map;

/** Finds an item by its id, or fails with a readable message. */
public final class Lookup {

    private Lookup() {
    }

    public static <T> T require(Map<String, T> items, String id, String label) {
        T item = items.get(id);
        if (item == null) {
            throw new LibraryException(label + " not found: " + id);
        }
        return item;
    }
}
