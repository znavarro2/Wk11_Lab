/**
 * @author rain
 * @date 12/3/2026
 */
package ca.campusbank.atm.dao;

import ca.campusbank.atm.model.BankTransaction;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionDao {

    public void insertTransaction(Connection conn, int accountId, String type,
                                  BigDecimal amount, BigDecimal balanceAfter) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, transaction_type, amount, balance_after) " +
                     "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setBigDecimal(4, balanceAfter);
            ps.executeUpdate();
        }
    }

    public List<BankTransaction> findByAccountIdNewestFirst(int accountId) throws SQLException {
        String sql = "SELECT transaction_id, account_id, transaction_type, amount, balance_after, transaction_time " +
                     "FROM transactions WHERE account_id = ? " +
                     "ORDER BY transaction_time DESC, transaction_id DESC";
        List<BankTransaction> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("transaction_time");
                    list.add(new BankTransaction(
                            rs.getLong("transaction_id"),
                            rs.getInt("account_id"),
                            rs.getString("transaction_type"),
                            rs.getBigDecimal("amount"),
                            rs.getBigDecimal("balance_after"),
                            ts != null ? ts.toLocalDateTime() : null
                    ));
                }
            }
        }
        return list;
    }
}