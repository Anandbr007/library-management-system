# Library Management System

A small Java 21 console project for running a library: books, copies across branches, patrons, lending, reservations, transfers and recommendations. Everything is in memory, as the assignment asks.

## Features

- **Books**: add, update, remove, and search by title, author or ISBN
- **Patrons**: register, update details, see borrowing history
- **Lending**: checkout and return (max 5 books, 14 days each)
- **Inventory**: available, borrowed and on-hold copies per branch
- **Reservations**: wait in line for a checked-out book and get notified when it is ready
- **Branches**: several branches, with copies transferred between them
- **Recommendations**: suggestions based on genres and authors a patron has borrowed

## Design patterns

- **Observer**: `ReservationService` tells its listeners (such as `PatronNotifier`) when a reserved copy is ready.
- **Strategy**: `SearchStrategy` (title, author, ISBN) and `RecommendationStrategy` can be swapped without changing the callers.
- **Factory**: `BookCopyFactory` is the only place that creates copies, and gives each one a unique ID.

## Run it

Requires JDK 21 and Maven.

```bash
mvn package
java -jar target/library-management-system-1.0.0.jar
```

Run the tests with `mvn test`.

## Class diagram

```mermaid
classDiagram
    class Library
    class BookCatalog
    class BookCopyFactory
    class Book
    class BookCopy
    class Branch
    class Patron
    class Loan
    class Reservation
    class LendingService
    class ReservationService
    class TransferService
    class SearchStrategy {
        <<interface>>
    }
    class RecommendationStrategy {
        <<interface>>
    }
    class LoanPolicy {
        <<interface>>
    }
    class AvailabilityListener {
        <<interface>>
    }
    class PatronNotifier
    class DefaultLoanPolicy
    class HistoryBasedRecommendation

    Library --> BookCatalog
    Library --> BookCopyFactory
    Library --> LendingService
    Library --> ReservationService
    Library --> TransferService
    Library --> RecommendationStrategy
    Library o-- Branch
    Library o-- Patron
    BookCatalog o-- Book
    BookCatalog ..> SearchStrategy
    BookCopyFactory ..> BookCopy
    Branch o-- BookCopy
    BookCopy --> Book
    Loan --> BookCopy
    Patron o-- Loan
    Reservation --> BookCopy
    LendingService --> LoanPolicy
    LendingService --> ReservationService
    ReservationService o-- Reservation
    ReservationService o-- AvailabilityListener
    TransferService --> ReservationService
    AvailabilityListener <|.. PatronNotifier
    LoanPolicy <|.. DefaultLoanPolicy
    RecommendationStrategy <|.. HistoryBasedRecommendation
```

## Project layout

- `library/` : `Library` (entry point) and `LibraryApp` (demo)
- `library/model/` : books, copies, patrons, loans, reservations, branches
- `library/catalog/`, `search/`, `lending/`, `reservation/`, `transfer/`, `recommendation/` : one package per feature
- `src/test/` : JUnit 5 tests
