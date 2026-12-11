package library.recommendation;

import library.model.Book;
import library.model.Patron;

import java.util.Collection;
import java.util.List;

/** Strategy pattern: any way of suggesting books to a patron. */
public interface RecommendationStrategy {

    List<Book> recommend(Patron patron, Collection<Book> catalog, int limit);
}
