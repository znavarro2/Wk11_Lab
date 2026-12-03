/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Account {
    private final int accountId;
    private final String accountNumber;
    private final String customerName;
    private final String pinHash;
    private final BigDecimal balance;
    private final LocalDateTime createdAt;

    public Account(int accountId, String accountNumber, String customerName,
                   String pinHash, BigDecimal balance, LocalDateTime createdAt) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customerName = customerName;
        this.pinHash = pinHash;
        this.balance = balance;
        this.createdAt = createdAt;
    }

    public int getAccountId() { return accountId; }
    public String getAccountNumber() { return accountNumber; }
    public String getCustomerName() { return customerName; }
    public String getPinHash() { return pinHash; }
    public BigDecimal getBalance() { return balance; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public String getMaskedAccountNumber() {
        if (accountNumber == null || accountNumber.length() <= 4) {
            return "****";
        }
        int visible = 4;
        return "*".repeat(accountNumber.length() - visible)
                + accountNumber.substring(accountNumber.length() - visible);
    }
}