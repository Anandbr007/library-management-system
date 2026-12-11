package library.lending;

import java.time.LocalDate;

/** Patrons can hold up to 5 books at once, for 14 days each. */
public class DefaultLoanPolicy implements LoanPolicy {

    private static final int MAX_ACTIVE_LOANS = 5;
    private static final int LOAN_DAYS = 14;

    @Override
    public int maxActiveLoans() {
        return MAX_ACTIVE_LOANS;
    }

    @Override
    public LocalDate dueDate(LocalDate borrowedOn) {
        return borrowedOn.plusDays(LOAN_DAYS);
    }
}
