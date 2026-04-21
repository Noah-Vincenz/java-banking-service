package interview;

import java.util.ArrayList;
import java.util.List;

// balance is int (not BigDecimal) because amounts are whole pennies and the domain has no fractional currency
public final class Account {
    private final String accountNumber;
    private int balance;
    private final List<Transaction> transactions = new ArrayList<>();

    public Account(String accountNumber, int initialDeposit) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Account number must not be null or blank");
        }
        if (initialDeposit < 0) {
            throw new NegativeAmountException("Cannot create account with negative initial deposit");
        }
        this.accountNumber = accountNumber;
        this.balance = initialDeposit;
        if (initialDeposit > 0) {
            transactions.add(new Transaction(accountNumber, TransactionType.DEPOSIT, initialDeposit));
        }
    }

    public int getBalance() {
        return balance;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    // package-private: must only be called through BankingService which holds the monitor lock
    void deposit(int amount) {
        if (amount < 0) {
            throw new NegativeAmountException("Cannot deposit negative amount");
        }
        // zero-amount deposits are intentionally allowed — matches domain expectation that a no-op deposit is valid
        transactions.add(new Transaction(accountNumber, TransactionType.DEPOSIT, amount));
        balance += amount;
    }

    // package-private: must only be called through BankingService which holds the monitor lock
    void withdraw(int amount) {
        if (amount < 0) {
            throw new NegativeAmountException("Cannot withdraw negative amount");
        }
        if (amount > balance) {
            throw new InsufficientFundsException("Cannot withdraw more than balance in account");
        }
        transactions.add(new Transaction(accountNumber, TransactionType.WITHDRAWAL, amount));
        balance -= amount;
    }

    public List<Transaction> getTransactionHistory() {
        return List.copyOf(transactions);
    }

    @Override
    public String toString() {
        return "Account{accountNumber='%s', balance=%d}".formatted(accountNumber, balance);
    }
}
