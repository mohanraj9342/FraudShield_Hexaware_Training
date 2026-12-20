package com.fraudshield.dao;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Core service contract for FraudShield risk scoring, card management, and flag review.
 */
public interface IFraudShieldService {

    void registerCard(Card card);

    void blockCard(int cardId, String reason) throws CardNotFoundException;

    void unblockCard(int cardId) throws CardNotFoundException;

    Transaction recordTransaction(int cardId, int merchantId, BigDecimal amount, LocalDateTime occurredAt)
            throws CardNotFoundException, CardBlockedException;

    double evaluateRisk(long transactionId);

    FraudFlag flagTransaction(long transactionId, double score, String reason);

    void reviewFlag(int flagId, boolean approve, String analystId);

    MerchantRiskSnapshot getMerchantRiskSnapshot(int merchantId);
}
