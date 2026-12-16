package com.fraudshield.entity;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Represents a fraud alert raised for analyst review.
 */
public class FraudFlag {
    private static final Set<String> VALID_REVIEW_STATUSES = Set.of("Pending", "Approved", "Rejected", "Escalated");

    private int flagID;
    private long transactionID;
    private double riskScore;
    private String reason;
    private LocalDateTime flaggedAt;
    private String reviewStatus = "Pending";

    public FraudFlag() {
    }

    public FraudFlag(int flagID, long transactionID, double riskScore, String reason, LocalDateTime flaggedAt, String reviewStatus) {
        setFlagID(flagID);
        setTransactionID(transactionID);
        setRiskScore(riskScore);
        setReason(reason);
        setFlaggedAt(flaggedAt);
        setReviewStatus(reviewStatus);
    }

    public int getFlagID() {
        return flagID;
    }

    public void setFlagID(int flagID) {
        this.flagID = EntityValidator.requirePositiveId(flagID, "FlagID");
    }

    public long getTransactionID() {
        return transactionID;
    }

    public void setTransactionID(long transactionID) {
        this.transactionID = EntityValidator.requirePositiveId(transactionID, "TransactionID");
    }

    public double getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(double riskScore) {
        this.riskScore = EntityValidator.requireRange(riskScore, 0.0, 100.0, "RiskScore");
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = EntityValidator.requireNonBlank(reason, "Reason");
    }

    public LocalDateTime getFlaggedAt() {
        return flaggedAt;
    }

    public void setFlaggedAt(LocalDateTime flaggedAt) {
        if (flaggedAt == null) {
            throw new IllegalArgumentException("FlaggedAt must not be null.");
        }
        this.flaggedAt = flaggedAt;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = EntityValidator.requireAllowed(reviewStatus, VALID_REVIEW_STATUSES, "ReviewStatus");
    }

    @Override
    public String toString() {
        return "FraudFlag{id=" + flagID + ", txID=" + transactionID + ", riskScore=" + riskScore
                + ", reason='" + reason + "', reviewStatus='" + reviewStatus + "'}";
    }
}
