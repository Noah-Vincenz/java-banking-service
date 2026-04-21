package interview;

public record Transaction(String accountNumber, TransactionType type, int amount) {}
