package com.bank.server;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Tasks 2, 3, 4, 5: all database work lives here.
 *  - Every SQL query uses a PreparedStatement (Task 4).
 *  - Every deposit/withdrawal also writes a row to the transactions table (Task 5).
 *  - Deposit/withdraw run as ONE database transaction: commit if everything works,
 *    rollback if anything fails.
 */
public class BankDAO {

    /** Used by the server at startup to check that MySQL is reachable. */
    public void checkConnection() throws SQLException {
        DBConnection.getConnection().close();     // if this works, MySQL is reachable
    }

    /** Returns the account holder's name if account number + PIN match, otherwise null. */
    public String login(int accountNo, String pin) throws SQLException {
        String sql = "SELECT holder_name FROM accounts WHERE account_no = ? AND pin = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountNo);
            ps.setString(2, pin);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("holder_name") : null;
            }
        }
    }

    public BigDecimal getBalance(int accountNo) throws SQLException, InvalidTransactionException {
        String sql = "SELECT balance FROM accounts WHERE account_no = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new InvalidTransactionException("Account not found.");
                }
                return rs.getBigDecimal("balance");
            }
        }
    }

    public BigDecimal deposit(int accountNo, BigDecimal amount)
            throws SQLException, InvalidTransactionException {
        return transact(accountNo, "DEPOSIT", amount);
    }

    public BigDecimal withdraw(int accountNo, BigDecimal amount)
            throws SQLException, InvalidTransactionException {
        return transact(accountNo, "WITHDRAW", amount);
    }

    /**
     * Does a deposit or withdrawal as a single database transaction:
     *   1. lock the account row and read the balance
     *   2. check the rules (enough money for a withdrawal)
     *   3. update the balance
     *   4. insert a row in the transactions table
     *   5. commit  (or rollback if anything above failed)
     * Returns the new balance.
     */
    private BigDecimal transact(int accountNo, String type, BigDecimal amount)
            throws SQLException, InvalidTransactionException {

        Connection con = null;
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);                       // start the transaction

            // 1. read the current balance (FOR UPDATE locks the row so two clients can't clash)
            BigDecimal balance;
            String selectSql = "SELECT balance FROM accounts WHERE account_no = ? FOR UPDATE";
            try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                ps.setInt(1, accountNo);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new InvalidTransactionException("Account not found.");
                    }
                    balance = rs.getBigDecimal("balance");
                }
            }

            // 2. apply the rules
            BigDecimal newBalance;
            if ("DEPOSIT".equals(type)) {
                newBalance = balance.add(amount);
            } else {
                if (balance.compareTo(amount) < 0) {
                    throw new InvalidTransactionException(
                            "Insufficient balance. Available: " + balance.toPlainString());
                }
                newBalance = balance.subtract(amount);
            }

            // 3. update the balance
            String updateSql = "UPDATE accounts SET balance = ? WHERE account_no = ?";
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setBigDecimal(1, newBalance);
                ps.setInt(2, accountNo);
                ps.executeUpdate();
            }

            // 4. record the transaction history
            String insertSql = "INSERT INTO transactions "
                    + "(account_no, txn_type, amount, balance_after) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, accountNo);
                ps.setString(2, type);
                ps.setBigDecimal(3, amount);
                ps.setBigDecimal(4, newBalance);
                ps.executeUpdate();
            }

            con.commit();                                    // 5. make it permanent
            return newBalance;

        } catch (SQLException | InvalidTransactionException e) {
            if (con != null) {
                try {
                    con.rollback();                          // undo everything on failure
                } catch (SQLException ignored) {
                    // nothing more we can do
                }
            }
            throw e;
        } finally {
            if (con != null) {
                try {
                    con.close();
                } catch (SQLException ignored) {
                    // ignore
                }
            }
        }
    }

    /** Returns the last 10 transactions of an account (newest first), one text line each. */
    public List<String> getHistory(int accountNo) throws SQLException {
        String sql = "SELECT txn_type, amount, balance_after, txn_time FROM transactions "
                + "WHERE account_no = ? ORDER BY txn_id DESC LIMIT 10";
        List<String> rows = new ArrayList<>();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp time = rs.getTimestamp("txn_time");
                    rows.add(String.format("%s | %-8s | %12s | Balance: %s",
                            fmt.format(time),
                            rs.getString("txn_type"),
                            rs.getBigDecimal("amount").toPlainString(),
                            rs.getBigDecimal("balance_after").toPlainString()));
                }
            }
        }
        return rows;
    }
}
