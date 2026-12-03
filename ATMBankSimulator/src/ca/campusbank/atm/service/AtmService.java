/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.service;

import ca.campusbank.atm.dao.AccountDao;
import ca.campusbank.atm.dao.DatabaseConnection;
import ca.campusbank.atm.dao.TransactionDao;
import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.model.BankTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class AtmService {
    private static final Pattern CURRENCY_PATTERN = Pattern.compile("^(0|[1-9]\\d*)(\\.\\d{1,2})?$");

    private final AccountDao accountDao = new AccountDao();
    private final TransactionDao transactionDao = new TransactionDao();

    public record TransactionResult(BigDecimal newBalance, String message) {}

    public Account authenticate(String accountNumber, String pin) throws SQLException {
        if (accountNumber == null || accountNumber.isBlank() || pin == null || pin.isBlank()) {
            throw new IllegalArgumentException("Account number and PIN are required.");
        }

        Optional<Account> accountOpt = accountDao.findByAccountNumber(accountNumber.trim());
        if (accountOpt.isEmpty() || !PinHasher.verifyPin(pin, accountOpt.get().getPinHash())) {
            throw new SecurityException("Invalid account number or PIN.");
        }
        return accountOpt.get();
    }

    public BigDecimal getBalance(int accountId) throws SQLException {
        return accountDao.findBalanceByAccountId(accountId)
                .orElseThrow(() -> new IllegalStateException("Account not found."));
    }

    public List<BankTransaction> getTransactionHistory(int accountId) throws SQLException {
        return transactionDao.findByAccountIdNewestFirst(accountId);
    }

    public BigDecimal parseAndValidateAmount(String rawInput) {
        if (rawInput == null) {
            throw new IllegalArgumentException("Please enter an amount.");
        }
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty() || !CURRENCY_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException(
                    "Enter a valid positive amount with up to two decimal places (e.g., 25.00)."
            );
        }
        BigDecimal amount = new BigDecimal(trimmed);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than $0.00.");
        }
        return amount.setScale(2);
    }

    public TransactionResult deposit(int accountId, String rawAmount) throws SQLException {
        BigDecimal amount = parseAndValidateAmount(rawAmount);
        return executeAtomicTransaction(accountId, "DEPOSIT", amount);
    }

    public TransactionResult withdraw(int accountId, String rawAmount) throws SQLException {
        BigDecimal amount = parseAndValidateAmount(rawAmount);
        return executeAtomicTransaction(accountId, "WITHDRAWAL", amount);
    }

    private TransactionResult executeAtomicTransaction(int accountId, String type, BigDecimal amount)
            throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal currentBalance = accountDao.lockAndGetBalance(conn, accountId);
                BigDecimal updatedBalance;

                if ("DEPOSIT".equals(type)) {
                    updatedBalance = currentBalance.add(amount).setScale(2);
                } else if ("WITHDRAWAL".equals(type)) {
                    if (currentBalance.compareTo(amount) < 0) {
                        throw new IllegalStateException("Insufficient funds for this withdrawal.");
                    }
                    updatedBalance = currentBalance.subtract(amount).setScale(2);
                } else {
                    throw new IllegalArgumentException("Unsupported transaction type: " + type);
                }

                accountDao.updateBalance(conn, accountId, updatedBalance);
                transactionDao.insertTransaction(conn, accountId, type, amount, updatedBalance);

                conn.commit();
                String label = "DEPOSIT".equals(type) ? "Deposit" : "Withdrawal";
                return new TransactionResult(
                        updatedBalance,
                        label + " of $" + amount + " completed."
                );
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof SQLException sqlEx) throw sqlEx;
                if (ex instanceof RuntimeException rtEx) throw rtEx;
                throw new SQLException("Transaction failed", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}