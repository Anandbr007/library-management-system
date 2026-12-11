package library.lending;

import java.time.LocalDate;

/** The rules for how many books a patron may hold and how long they can keep them. */
public interface LoanPolicy {

    int maxActiveLoans();

    LocalDate dueDate(LocalDate borrowedOn);
}
