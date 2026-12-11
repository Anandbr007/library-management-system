package library.recommendation;

import library.model.Book;
import library.model.Loan;
import library.model.Patron;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Scores each unread book by how often the patron has borrowed its genre and author,
 * plus a bonus for preferred genres. A small min-heap keeps only the top results,
 * so the cost is O(n log k) for n books and k recommendations.
 */
public class HistoryBasedRecommendation implements RecommendationStrategy {

    private static final int GENRE_WEIGHT = 2;
    private static final int AUTHOR_WEIGHT = 3;
    private static final int PREFERRED_GENRE_BONUS = 2;

    private record Scored(Book book, int score) {
    }

    @Override
    public List<Book> recommend(Patron patron, Collection<Book> catalog, int limit) {
        Map<String, Integer> genreScores = new HashMap<>();
        Map<String, Integer> authorScores = new HashMap<>();
        Set<String> alreadyBorrowed = new HashSet<>();

        for (Loan loan : patron.getBorrowHistory()) {
            Book book = loan.getBook();
            alreadyBorrowed.add(book.getIsbn());
            genreScores.merge(book.getGenre(), 1, Integer::sum);
            authorScores.merge(book.getAuthor(), 1, Integer::sum);
        }
        for (String genre : patron.getPreferredGenres()) {
            genreScores.merge(genre, PREFERRED_GENRE_BONUS, Integer::sum);
        }

        // Weakest candidate sits on top so it can be evicted first.
        Comparator<Scored> weakestFirst = Comparator.comparingInt(Scored::score)
                .thenComparing(s -> s.book().getTitle(), Comparator.reverseOrder());
        PriorityQueue<Scored> topPicks = new PriorityQueue<>(weakestFirst);

        for (Book book : catalog) {
            if (alreadyBorrowed.contains(book.getIsbn())) {
                continue;
            }
            int score = genreScores.getOrDefault(book.getGenre(), 0) * GENRE_WEIGHT
                    + authorScores.getOrDefault(book.getAuthor(), 0) * AUTHOR_WEIGHT;
            if (score == 0) {
                continue;
            }
            topPicks.offer(new Scored(book, score));
            if (topPicks.size() > limit) {
                topPicks.poll();
            }
        }

        List<Book> result = new ArrayList<>();
        while (!topPicks.isEmpty()) {
            result.add(0, topPicks.poll().book());
        }
        return result;
    }
}
