package com.fraudshield.dao;

import java.time.Instant;

/**
 * Immutable snapshot of a merchant's live risk posture.
 */
public record MerchantRiskSnapshot(
        int merchantID,
        String merchantName,
        long totalTransactions,
        long flaggedTransactions,
        double averageRiskScore,
        Instant capturedAt
) {
}
