/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BankTransaction {
    private final long transactionId;
    private final int accountId;
    private final String transactionType;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final LocalDateTime transactionTime;

    public BankTransaction(long transactionId, int accountId, String transactionType,
                           BigDecimal amount, BigDecimal balanceAfter, LocalDateTime transactionTime) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.transactionTime = transactionTime;
    }

    public long getTransactionId() { return transactionId; }
    public int getAccountId() { return accountId; }
    public String getTransactionType() { return transactionType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public LocalDateTime getTransactionTime() { return transactionTime; }
}