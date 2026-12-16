package com.fraudshield.entity;

import java.math.BigDecimal;

/**
 * Debit card instrument carrying a lower direct-account risk weight.
 */
public class DebitCard extends PaymentInstrument {
    private static final double DEBIT_RISK_WEIGHT = 1.05;

    private BigDecimal dailyLimit;

    public DebitCard() {
    }

    public DebitCard(int cardID, String cardNumberMasked, BigDecimal dailyLimit) {
        super(cardID, cardNumberMasked);
        setDailyLimit(dailyLimit);
    }

    public BigDecimal getDailyLimit() {
        return dailyLimit;
    }

    public void setDailyLimit(BigDecimal dailyLimit) {
        this.dailyLimit = EntityValidator.requirePositiveAmount(dailyLimit, "DailyLimit");
    }

    @Override
    public String getInstrumentType() {
        return "DebitCard";
    }

    @Override
    public double getRiskWeight() {
        return DEBIT_RISK_WEIGHT;
    }
}
