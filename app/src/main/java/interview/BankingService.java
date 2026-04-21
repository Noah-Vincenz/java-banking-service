package interview;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe banking service.
 * <p>
 * Concurrency model: accounts are stored in a {@link ConcurrentHashMap} so lookups and
 * insertions are lock-free. All mutations to an individual account (deposit, withdraw,
 * getBalance, getTransactionHistory) are guarded by {@code synchronized(account)}.
 * Transfers acquire locks on both accounts in account-number order to prevent deadlocks.
 */
public class BankingService {

    private final Map<String, Account> accounts = new ConcurrentHashMap<>();

    public void openAccount(String accountNumber, int amount) {
        Account newAccount = new Account(accountNumber, amount);
        Account existing = accounts.putIfAbsent(accountNumber, newAccount);
        if (existing != null) {
            throw new DuplicateAccountException("An account with given account number already exists");
        }
    }

    // synchronized for happens-before visibility — ensures the caller sees the latest balance
    // written by a concurrent deposit/withdraw on another thread
    public int getBalance(String accountNumber) {
        Account account = getAccountOrThrow(accountNumber, "No account with given account number exists");
        synchronized (account) {
            return account.getBalance();
        }
    }

    public void deposit(String accountNumber, int amount) {
        Account account = getAccountOrThrow(accountNumber, "An account with given account number does not exist");
        synchronized (account) {
            account.deposit(amount);
        }
    }

    public void withdraw(String accountNumber, int amount) {
        Account account = getAccountOrThrow(accountNumber, "An account with given account number does not exist");
        synchronized (account) {
            account.withdraw(amount);
        }
    }

    public void transfer(String fromAccountNumber, String toAccountNumber, int amount) {
        if (fromAccountNumber.equals(toAccountNumber)) {
            throw new SameAccountTransferException("Cannot transfer to the same account");
        }
        if (amount < 0) {
            throw new NegativeAmountException("Transfer amount must not be negative");
        }
        Account fromAccount = getAccountOrThrow(fromAccountNumber, "Source account does not exist");
        Account toAccount = getAccountOrThrow(toAccountNumber, "Destination account does not exist");

        // lock ordering by account number to prevent deadlocks — without a consistent order,
        // thread 1 locking A→B while thread 2 locks B→A would deadlock
        Account firstLock = fromAccountNumber.compareTo(toAccountNumber) < 0 ? fromAccount : toAccount;
        Account secondLock = fromAccountNumber.compareTo(toAccountNumber) < 0 ? toAccount : fromAccount;

        synchronized (firstLock) {
            synchronized (secondLock) {
                fromAccount.withdraw(amount);
                toAccount.deposit(amount);
            }
        }
    }

    public List<Transaction> getTransactionHistory(String accountNumber) {
        Account account = getAccountOrThrow(accountNumber, "An account with given account number does not exist");
        synchronized (account) {
            return account.getTransactionHistory();
        }
    }

    private Account getAccountOrThrow(String accountNumber, String errorMessage) {
        Account account = accounts.get(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException(errorMessage);
        }
        return account;
    }
}
