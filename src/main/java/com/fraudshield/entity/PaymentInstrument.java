package com.fraudshield.entity;

/**
 * Abstract base type for payment instruments contributing polymorphic risk weights.
 */
public abstract class PaymentInstrument {
    private int cardID;
    private String cardNumberMasked;

    protected PaymentInstrument() {
    }

    protected PaymentInstrument(int cardID, String cardNumberMasked) {
        setCardID(cardID);
        setCardNumberMasked(cardNumberMasked);
    }

    public int getCardID() {
        return cardID;
    }

    public void setCardID(int cardID) {
        this.cardID = EntityValidator.requirePositiveId(cardID, "CardID");
    }

    public String getCardNumberMasked() {
        return cardNumberMasked;
    }

    public void setCardNumberMasked(String cardNumberMasked) {
        this.cardNumberMasked = EntityValidator.requireNonBlank(cardNumberMasked, "CardNumberMasked");
    }

    public abstract String getInstrumentType();

    public abstract double getRiskWeight();

    /**
     * Applies this instrument's polymorphic weight to a base risk score (capped at 100.0).
     */
    public double calculateWeightedRisk(double baseRiskScore) {
        EntityValidator.requireRange(baseRiskScore, 0.0, 100.0, "BaseRiskScore");
        return Math.min(100.0, Math.round(baseRiskScore * getRiskWeight() * 100.0) / 100.0);
    }
}
