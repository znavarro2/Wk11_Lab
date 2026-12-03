/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.dao;

import ca.campusbank.atm.model.Account;
import java.math.BigDecimal;
import java.sql.*;
import java.util.Optional;

public class AccountDao {

    public Optional<Account> findByAccountNumber(String accountNumber) throws SQLException {
        String sql = "SELECT account_id, account_number, customer_name, pin_hash, balance, created_at " +
                     "FROM accounts WHERE account_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("created_at");
                    return Optional.of(new Account(
                            rs.getInt("account_id"),
                            rs.getString("account_number"),
                            rs.getString("customer_name"),
                            rs.getString("pin_hash"),
                            rs.getBigDecimal("balance"),
                            ts != null ? ts.toLocalDateTime() : null
                    ));
                }
                return Optional.empty();
            }
        }
    }

    public Optional<BigDecimal> findBalanceByAccountId(int accountId) throws SQLException {
        String sql = "SELECT balance FROM accounts WHERE account_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getBigDecimal("balance"));
                }
                return Optional.empty();
            }
        }
    }

    public BigDecimal lockAndGetBalance(Connection conn, int accountId) throws SQLException {
        String sql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Account not found (ID: " + accountId + ").");
                }
                return rs.getBigDecimal("balance");
            }
        }
    }

    public void updateBalance(Connection conn, int accountId, BigDecimal newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, newBalance);
            ps.setInt(2, accountId);
            int updated = ps.executeUpdate();
            if (updated != 1) {
                throw new SQLException("Failed to update balance for account ID: " + accountId);
            }
        }
    }
}