# Java Banking Service

A thread-safe in-memory banking service built with Java 21 and Gradle.

## Features

- **Account management** — open accounts with unique account numbers and an initial deposit
- **Deposits & withdrawals** — with validation for negative amounts and insufficient funds
- **Transfers** — move funds between accounts atomically with deadlock-free locking
- **Transaction history** — chronological, immutable record of all deposits and withdrawals
- **Thread safety** — all operations are safe for concurrent access from multiple threads

## Project Structure

```
app/src/main/java/interview/
├── BankingService.java          # service layer — all public operations, holds concurrency locks
├── Account.java                 # domain model — balance, transaction list, deposit/withdraw logic
├── Transaction.java             # Java record — immutable value object (accountNumber, type, amount)
├── TransactionType.java         # enum — DEPOSIT, WITHDRAWAL
├── BankingException.java        # base runtime exception for all banking errors
├── AccountNotFoundException.java
├── DuplicateAccountException.java
├── InsufficientFundsException.java
├── NegativeAmountException.java
└── SameAccountTransferException.java
```

## Concurrency Model

Accounts are stored in a `ConcurrentHashMap` for lock-free lookups. All mutations to an individual account (`deposit`, `withdraw`, `getBalance`, `getTransactionHistory`) are guarded by `synchronized(account)` — the account object itself acts as the monitor.

Transfers acquire locks on **both** accounts in account-number order to prevent deadlocks. Without a consistent ordering, two concurrent transfers (A→B and B→A) could each hold one lock and wait for the other indefinitely.

`Account` is `final` and its mutation methods are package-private, enforcing that all writes go through `BankingService` which holds the appropriate locks.

## Design Decisions

| Decision | Rationale |
|---|---|
| `int` for balance (not `BigDecimal`) | Amounts represent whole pennies; integer arithmetic avoids floating-point issues and is simpler |
| `Transaction` as a Java record | Records provide `equals()`, `hashCode()`, `toString()` for free and signal immutability |
| `Account` is `final` | Prevents subclassing that could break thread-safety invariants |
| `deposit()`/`withdraw()` are package-private | Forces all mutations through `BankingService`, which manages synchronization |
| `List.copyOf()` for transaction history | Returns an unmodifiable snapshot, preventing callers from corrupting internal state |
| Zero-amount deposits/withdrawals are allowed | A no-op is a valid operation; they are recorded in the transaction history |

## Running

**Prerequisites:** Java 21+

```bash
# run tests
./gradlew test

# run the application
./gradlew run
```

## Tests

- **`BankingServiceTest`** (31 tests) — covers all operations, edge cases (zero amounts, exact balance withdrawals), error paths, and transaction history correctness
- **`BankingServiceConcurrencyTest`** (5 tests) — verifies thread safety with 100-200 concurrent threads per test:
  - Concurrent deposits produce correct balance
  - Concurrent withdrawals never overdraw
  - Concurrent transfers conserve total money (no deadlocks)
  - Concurrent account opens allow exactly one success
  - Concurrent deposits produce correct transaction history
