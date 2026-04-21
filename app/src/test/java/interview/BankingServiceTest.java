package interview;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class BankingServiceTest {

    private BankingService service;

    @BeforeEach
    void setUp() {
        service = new BankingService();
    }

    @Test
    public void test_userCanOpenAccount() {
        assertDoesNotThrow(() -> service.openAccount("123", 100));
    }

    @Test
    public void test_userCanCheckAccountBalance() {
        service.openAccount("123", 150);
        assertEquals(150, service.getBalance("123"));
    }

    @Test
    public void test_userCannotOpenAccountWhenAccountNumberExists() {
        assertDoesNotThrow(() -> service.openAccount("123", 100));

        // open new account but with same account number
        DuplicateAccountException exception = assertThrows(DuplicateAccountException.class, () -> service.openAccount("123", 110));
        assertEquals("An account with given account number already exists", exception.getMessage());
    }

    @Test
    public void test_userCannotCheckAccountBalanceWhenAccountNumberDoesNotExist() {
        service.openAccount("123", 150);

        // get balance on non-existing account number
        AccountNotFoundException exception = assertThrows(AccountNotFoundException.class, () -> service.getBalance("1234"));
        assertEquals("No account with given account number exists", exception.getMessage());
    }

    @Test
    public void test_userCannotOpenAccountWithNegativeAmount() {
        // opening account with negative balance
        NegativeAmountException exception = assertThrows(NegativeAmountException.class, () -> service.openAccount("123", -100));
        assertEquals("Cannot create account with negative initial deposit", exception.getMessage());
    }

    @Test
    public void test_deposit() {
        service.openAccount("123", 150);
        service.deposit("123", 100);
        assertEquals(250, service.getBalance("123"));
    }

    @Test
    public void test_withdraw() {
        service.openAccount("123", 150);
        service.withdraw("123", 100);
        assertEquals(50, service.getBalance("123"));
    }

    @Test
    public void test_depositWithNegativeAmountThrowsException() {
        service.openAccount("123", 100);

        NegativeAmountException exception = assertThrows(
            NegativeAmountException.class,
            () -> service.deposit("123", -50)
        );
        assertEquals("Cannot deposit negative amount", exception.getMessage());
    }

    @Test
    public void test_depositForNonExistentAccountThrowsException() {
        AccountNotFoundException exception = assertThrows(
            AccountNotFoundException.class,
            () -> service.deposit("999", 100)
        );
        assertEquals("An account with given account number does not exist", exception.getMessage());
    }

    @Test
    public void test_withdrawWithNegativeAmountThrowsException() {
        service.openAccount("123", 100);

        NegativeAmountException exception = assertThrows(
            NegativeAmountException.class,
            () -> service.withdraw("123", -50)
        );
        assertEquals("Cannot withdraw negative amount", exception.getMessage());
    }

    @Test
    public void test_withdrawForNonExistentAccountThrowsException() {
        AccountNotFoundException exception = assertThrows(
            AccountNotFoundException.class,
            () -> service.withdraw("999", 50)
        );
        assertEquals("An account with given account number does not exist", exception.getMessage());
    }

    @Test
    public void test_withdrawWhenAmountExceedsBalanceThrowsException() {
        service.openAccount("123", 100);

        InsufficientFundsException exception = assertThrows(
            InsufficientFundsException.class,
            () -> service.withdraw("123", 200)
        );
        assertEquals("Cannot withdraw more than balance in account", exception.getMessage());
    }

    @Test
    public void test_depositZeroAmount() {
        service.openAccount("123", 100);
        service.deposit("123", 0);
        assertEquals(100, service.getBalance("123"));
    }

    @Test
    public void test_withdrawZeroAmount() {
        service.openAccount("123", 100);
        service.withdraw("123", 0);
        assertEquals(100, service.getBalance("123"));
    }

    @Test
    public void test_withdrawExactBalance() {
        service.openAccount("123", 100);
        service.withdraw("123", 100);
        assertEquals(0, service.getBalance("123"));
    }

    @Test
    public void test_openAccountWithZeroBalance() {
        service.openAccount("123", 0);
        assertEquals(0, service.getBalance("123"));
    }

    @Test
    public void test_multipleDepositsAndWithdrawals() {
        service.openAccount("123", 100);
        service.deposit("123", 50);
        service.withdraw("123", 30);
        service.deposit("123", 200);
        service.withdraw("123", 120);
        assertEquals(200, service.getBalance("123"));
    }

    @Test
    public void test_transactionHistoryAfterDeposit() {
        service.openAccount("123", 100);
        service.deposit("123", 50);

        List<Transaction> history = service.getTransactionHistory("123");
        assertEquals(2, history.size());
        assertTransaction(history.get(0), TransactionType.DEPOSIT, 100);
        assertTransaction(history.get(1), TransactionType.DEPOSIT, 50);
    }

    @Test
    public void test_transactionHistoryAfterWithdrawal() {
        service.openAccount("123", 100);
        service.withdraw("123", 30);

        List<Transaction> history = service.getTransactionHistory("123");
        assertEquals(2, history.size());
        assertTransaction(history.get(0), TransactionType.DEPOSIT, 100);
        assertTransaction(history.get(1), TransactionType.WITHDRAWAL, 30);
    }

    @Test
    public void test_transactionHistoryAfterMultipleOperations() {
        service.openAccount("123", 100);
        service.deposit("123", 50);
        service.withdraw("123", 30);
        service.deposit("123", 200);

        List<Transaction> history = service.getTransactionHistory("123");
        assertEquals(4, history.size());
        assertTransaction(history.get(0), TransactionType.DEPOSIT, 100);
        assertTransaction(history.get(1), TransactionType.DEPOSIT, 50);
        assertTransaction(history.get(2), TransactionType.WITHDRAWAL, 30);
        assertTransaction(history.get(3), TransactionType.DEPOSIT, 200);
    }

    @Test
    public void test_transactionHistoryForNewAccountWithInitialDeposit() {
        service.openAccount("123", 100);

        List<Transaction> history = service.getTransactionHistory("123");
        assertEquals(1, history.size());
        assertTransaction(history.get(0), TransactionType.DEPOSIT, 100);
        assertEquals("123", history.get(0).accountNumber());
    }

    @Test
    public void test_transactionHistoryForNewAccountWithZeroBalance() {
        service.openAccount("123", 0);

        List<Transaction> history = service.getTransactionHistory("123");
        assertTrue(history.isEmpty());
    }

    @Test
    public void test_transactionHistoryForNonExistentAccountThrowsException() {
        AccountNotFoundException exception = assertThrows(
            AccountNotFoundException.class,
            () -> service.getTransactionHistory("999")
        );
        assertEquals("An account with given account number does not exist", exception.getMessage());
    }

    @Test
    public void test_transactionHistoryIsUnmodifiable() {
        service.openAccount("123", 100);

        List<Transaction> history = service.getTransactionHistory("123");
        assertThrows(UnsupportedOperationException.class, () -> history.add(
            new Transaction("123", TransactionType.DEPOSIT, 999)
        ));
    }

    @Test
    public void test_transfer() {
        service.openAccount("123", 200);
        service.openAccount("456", 100);
        service.transfer("123", "456", 50);
        assertEquals(150, service.getBalance("123"));
        assertEquals(150, service.getBalance("456"));
    }

    @Test
    public void test_transferRecordsTransactionHistory() {
        service.openAccount("123", 200);
        service.openAccount("456", 100);
        service.transfer("123", "456", 50);

        List<Transaction> sourceHistory = service.getTransactionHistory("123");
        assertEquals(2, sourceHistory.size());
        assertTransaction(sourceHistory.get(0), TransactionType.DEPOSIT, 200);
        assertTransaction(sourceHistory.get(1), TransactionType.WITHDRAWAL, 50);

        List<Transaction> destHistory = service.getTransactionHistory("456");
        assertEquals(2, destHistory.size());
        assertTransaction(destHistory.get(0), TransactionType.DEPOSIT, 100);
        assertTransaction(destHistory.get(1), TransactionType.DEPOSIT, 50);
    }

    @Test
    public void test_transferFromNonExistentAccountThrowsException() {
        service.openAccount("456", 100);

        AccountNotFoundException exception = assertThrows(
            AccountNotFoundException.class,
            () -> service.transfer("999", "456", 50)
        );
        assertEquals("Source account does not exist", exception.getMessage());
    }

    @Test
    public void test_transferToNonExistentAccountThrowsException() {
        service.openAccount("123", 200);

        AccountNotFoundException exception = assertThrows(
            AccountNotFoundException.class,
            () -> service.transfer("123", "999", 50)
        );
        assertEquals("Destination account does not exist", exception.getMessage());
    }

    @Test
    public void test_transferInsufficientFundsThrowsException() {
        service.openAccount("123", 50);
        service.openAccount("456", 100);

        InsufficientFundsException exception = assertThrows(
            InsufficientFundsException.class,
            () -> service.transfer("123", "456", 200)
        );
        assertEquals("Cannot withdraw more than balance in account", exception.getMessage());
    }

    @Test
    public void test_transferToSameAccountThrowsException() {
        service.openAccount("123", 200);

        SameAccountTransferException exception = assertThrows(
            SameAccountTransferException.class,
            () -> service.transfer("123", "123", 50)
        );
        assertEquals("Cannot transfer to the same account", exception.getMessage());
    }

    @Test
    public void test_transferNegativeAmountThrowsException() {
        service.openAccount("123", 200);
        service.openAccount("456", 100);

        NegativeAmountException exception = assertThrows(
            NegativeAmountException.class,
            () -> service.transfer("123", "456", -50)
        );
        assertEquals("Transfer amount must not be negative", exception.getMessage());
    }

    private static void assertTransaction(Transaction t, TransactionType type, int amount) {
        assertEquals(type, t.type());
        assertEquals(amount, t.amount());
    }
}
