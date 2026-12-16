package com.fraudshield.entity;

import java.math.BigDecimal;

/**
 * Credit card instrument carrying a higher card-not-present risk weight.
 */
public class CreditCard extends PaymentInstrument {
    private static final double CREDIT_RISK_WEIGHT = 1.35;

    private BigDecimal creditLimit;

    public CreditCard() {
    }

    public CreditCard(int cardID, String cardNumberMasked, BigDecimal creditLimit) {
        super(cardID, cardNumberMasked);
        setCreditLimit(creditLimit);
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = EntityValidator.requirePositiveAmount(creditLimit, "CreditLimit");
    }

    @Override
    public String getInstrumentType() {
        return "CreditCard";
    }

    @Override
    public double getRiskWeight() {
        return CREDIT_RISK_WEIGHT;
    }
}
