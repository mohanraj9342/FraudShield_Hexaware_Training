package com.fraudshield.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * Represents a card-not-present payment transaction.
 */
public class Transaction {
    private static final Set<String> VALID_STATUSES = Set.of("Pending", "Approved", "Flagged", "Declined", "Blocked");

    private long transactionID;
    private int cardID;
    private int merchantID;
    private BigDecimal amount;
    private LocalDateTime occurredAt;
    private String status = "Pending";

    public Transaction() {
    }

    public Transaction(long transactionID, int cardID, int merchantID, BigDecimal amount, LocalDateTime occurredAt, String status) {
        setTransactionID(transactionID);
        setCardID(cardID);
        setMerchantID(merchantID);
        setAmount(amount);
        setOccurredAt(occurredAt);
        setStatus(status);
    }

    public long getTransactionID() {
        return transactionID;
    }

    public void setTransactionID(long transactionID) {
        this.transactionID = EntityValidator.requirePositiveId(transactionID, "TransactionID");
    }

    public int getCardID() {
        return cardID;
    }

    public void setCardID(int cardID) {
        this.cardID = EntityValidator.requirePositiveId(cardID, "CardID");
    }

    public int getMerchantID() {
        return merchantID;
    }

    public void setMerchantID(int merchantID) {
        this.merchantID = EntityValidator.requirePositiveId(merchantID, "MerchantID");
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = EntityValidator.requirePositiveAmount(amount, "Amount");
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        if (occurredAt == null) {
            throw new IllegalArgumentException("OccurredAt must not be null.");
        }
        this.occurredAt = occurredAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = EntityValidator.requireAllowed(status, VALID_STATUSES, "Transaction Status");
    }

    @Override
    public String toString() {
        return "Transaction{id=" + transactionID + ", cardID=" + cardID + ", merchantID=" + merchantID
                + ", amount=" + amount + ", occurredAt=" + occurredAt + ", status='" + status + "'}";
    }
}
