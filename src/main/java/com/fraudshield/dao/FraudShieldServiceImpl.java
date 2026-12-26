package com.fraudshield.dao;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;
import com.fraudshield.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/**
 * JDBC implementation of IFraudShieldService using parameterised queries,
 * batch inserts, and atomic transactions (Sprint 4 - S4-T3, S4-T4).
 */
public class FraudShieldServiceImpl implements IFraudShieldService {

    private static Connection connection;

    public FraudShieldServiceImpl() {
        try {
            connection = DBConnection.getConnection();
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to initialize database connection.", ex);
        }
    }

    public FraudShieldServiceImpl(Connection existingConnection) {
        connection = existingConnection;
    }

    @Override
    public void registerCard(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card must not be null.");
        }
        String sql = "INSERT INTO Card (CustomerID, CardNumberMasked, Status) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, card.getCustomerID());
            ps.setString(2, card.getCardNumberMasked());
            ps.setString(3, card.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    card.setCardID(keys.getInt(1));
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error registering card.", ex);
        }
    }

    @Override
    public void blockCard(int cardId, String reason) throws CardNotFoundException {
        updateCardStatus(cardId, "Blocked");
    }

    @Override
    public void unblockCard(int cardId) throws CardNotFoundException {
        updateCardStatus(cardId, "Active");
    }

    private void updateCardStatus(int cardId, String newStatus) throws CardNotFoundException {
        String sql = "UPDATE Card SET Status = ? WHERE CardID = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, cardId);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new CardNotFoundException("Card not found: " + cardId);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error updating card status for card " + cardId, ex);
        }
    }

    @Override
    public Transaction recordTransaction(int cardId, int merchantId, BigDecimal amount, LocalDateTime occurredAt)
            throws CardNotFoundException, CardBlockedException {
        String cardStatus;
        try {
            cardStatus = fetchCardStatus(cardId);
        } catch (SQLException ex) {
            throw new IllegalStateException("Error checking card status for card " + cardId, ex);
        }
        if (cardStatus == null) {
            throw new CardNotFoundException("Card not found: " + cardId);
        }
        if ("Blocked".equalsIgnoreCase(cardStatus)) {
            throw new CardBlockedException("Card " + cardId + " is currently Blocked.");
        }

        String sql = "INSERT INTO `Transaction` (CardID, MerchantID, Amount, OccurredAt, Status) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cardId);
            ps.setInt(2, merchantId);
            ps.setBigDecimal(3, amount);
            ps.setTimestamp(4, Timestamp.valueOf(occurredAt));
            ps.setString(5, "Pending");
            ps.executeUpdate();

            long generatedId = 0;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    generatedId = keys.getLong(1);
                }
            }
            return new Transaction(generatedId, cardId, merchantId, amount, occurredAt, "Pending");
        } catch (SQLException ex) {
            throw new IllegalStateException("Error recording transaction.", ex);
        }
    }

    /**
     * Flushes a buffer of transactions using JDBC parameterised batch execution.
     */
    public int[] recordTransactionsBatch(List<Transaction> batch) {
        if (batch == null || batch.isEmpty()) {
            return new int[0];
        }
        String sql = "INSERT INTO `Transaction` (CardID, MerchantID, Amount, OccurredAt, Status) VALUES (?, ?, ?, ?, ?)";
        try {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                for (Transaction tx : batch) {
                    ps.setInt(1, tx.getCardID());
                    ps.setInt(2, tx.getMerchantID());
                    ps.setBigDecimal(3, tx.getAmount());
                    ps.setTimestamp(4, Timestamp.valueOf(tx.getOccurredAt()));
                    ps.setString(5, tx.getStatus());
                    ps.addBatch();
                }
                int[] counts = ps.executeBatch();
                connection.commit();
                return counts;
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error executing transaction batch.", ex);
        }
    }

    @Override
    public double evaluateRisk(long transactionId) {
        String txSql = "SELECT CardID, Amount, OccurredAt FROM `Transaction` WHERE TransactionID = ?";
        try (PreparedStatement ps = connection.prepareStatement(txSql)) {
            ps.setLong(1, transactionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Transaction not found: " + transactionId);
                }
                int cardId = rs.getInt("CardID");
                BigDecimal amount = rs.getBigDecimal("Amount");
                Timestamp occurredAt = rs.getTimestamp("OccurredAt");

                double score = 10.0;
                if (amount.compareTo(new BigDecimal("5000.00")) >= 0) {
                    score += 45.0;
                } else if (amount.compareTo(new BigDecimal("2500.00")) >= 0) {
                    score += 30.0;
                } else if (amount.compareTo(new BigDecimal("1000.00")) >= 0) {
                    score += 15.0;
                }

                int velocityCount = countRecentTransactions(cardId, occurredAt.toLocalDateTime().minusSeconds(60), occurredAt.toLocalDateTime());
                if (velocityCount > InMemoryFraudShieldService.DEFAULT_MAX_TX_PER_WINDOW) {
                    score += 55.0;
                } else if (velocityCount >= InMemoryFraudShieldService.DEFAULT_MAX_TX_PER_WINDOW) {
                    score += 20.0;
                }
                return Math.min(100.0, score);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error evaluating risk for transaction " + transactionId, ex);
        }
    }

    @Override
    public FraudFlag flagTransaction(long transactionId, double score, String reason) {
        String insertFlagSql = "INSERT INTO FraudFlag (TransactionID, RiskScore, Reason, FlaggedAt, ReviewStatus) VALUES (?, ?, ?, ?, ?)";
        String updateTxSql = "UPDATE `Transaction` SET Status = ? WHERE TransactionID = ?";
        LocalDateTime now = LocalDateTime.now();

        try {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement insertPs = connection.prepareStatement(insertFlagSql, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement updatePs = connection.prepareStatement(updateTxSql)) {

                insertPs.setLong(1, transactionId);
                insertPs.setDouble(2, score);
                insertPs.setString(3, reason);
                insertPs.setTimestamp(4, Timestamp.valueOf(now));
                insertPs.setString(5, "Pending");
                insertPs.executeUpdate();

                int flagId = 0;
                try (ResultSet keys = insertPs.getGeneratedKeys()) {
                    if (keys.next()) {
                        flagId = keys.getInt(1);
                    }
                }

                updatePs.setString(1, "Flagged");
                updatePs.setLong(2, transactionId);
                updatePs.executeUpdate();

                connection.commit();
                return new FraudFlag(flagId, transactionId, score, reason, now, "Pending");
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error flagging transaction " + transactionId, ex);
        }
    }

    @Override
    public void reviewFlag(int flagId, boolean approve, String analystId) {
        String reviewStatus = approve ? "Approved" : "Rejected";
        String updateFlagSql = "UPDATE FraudFlag SET ReviewStatus = ? WHERE FlagID = ?";
        String findCardSql = "SELECT t.CardID FROM FraudFlag f JOIN `Transaction` t ON f.TransactionID = t.TransactionID WHERE f.FlagID = ?";
        String updateCardSql = "UPDATE Card SET Status = ? WHERE CardID = ?";

        try {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement flagPs = connection.prepareStatement(updateFlagSql);
                 PreparedStatement findCardPs = connection.prepareStatement(findCardSql);
                 PreparedStatement cardPs = connection.prepareStatement(updateCardSql)) {

                flagPs.setString(1, reviewStatus);
                flagPs.setInt(2, flagId);
                int updated = flagPs.executeUpdate();
                if (updated == 0) {
                    throw new IllegalArgumentException("FraudFlag not found: " + flagId);
                }

                if (approve) {
                    findCardPs.setInt(1, flagId);
                    try (ResultSet rs = findCardPs.executeQuery()) {
                        if (rs.next()) {
                            cardPs.setString(1, "Blocked");
                            cardPs.setInt(2, rs.getInt("CardID"));
                            cardPs.executeUpdate();
                        }
                    }
                }

                connection.commit();
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error reviewing fraud flag " + flagId, ex);
        }
    }

    @Override
    public MerchantRiskSnapshot getMerchantRiskSnapshot(int merchantId) {
        String sql = """
                SELECT m.MerchantName,
                       COUNT(DISTINCT t.TransactionID) AS TotalTx,
                       COUNT(DISTINCT f.FlagID) AS FlaggedTx,
                       COALESCE(AVG(f.RiskScore), 0.0) AS AvgScore
                FROM Merchant m
                LEFT JOIN `Transaction` t ON m.MerchantID = t.MerchantID
                LEFT JOIN FraudFlag f ON t.TransactionID = f.TransactionID
                WHERE m.MerchantID = ?
                GROUP BY m.MerchantID, m.MerchantName
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, merchantId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new MerchantRiskSnapshot(merchantId, "Unknown", 0, 0, 0.0, Instant.now());
                }
                double avg = Math.round(rs.getDouble("AvgScore") * 100.0) / 100.0;
                return new MerchantRiskSnapshot(
                        merchantId,
                        rs.getString("MerchantName"),
                        rs.getLong("TotalTx"),
                        rs.getLong("FlaggedTx"),
                        avg,
                        Instant.now()
                );
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Error loading snapshot for merchant " + merchantId, ex);
        }
    }

    private String fetchCardStatus(int cardId) throws SQLException {
        String sql = "SELECT Status FROM Card WHERE CardID = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, cardId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("Status") : null;
            }
        }
    }

    private int countRecentTransactions(int cardId, LocalDateTime from, LocalDateTime to) throws SQLException {
        String sql = "SELECT COUNT(*) FROM `Transaction` WHERE CardID = ? AND OccurredAt BETWEEN ? AND ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, cardId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
