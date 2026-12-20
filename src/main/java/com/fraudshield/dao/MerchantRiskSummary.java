package com.fraudshield.dao;

/**
 * Immutable summary object for top-risk merchant analytics.
 */
public record MerchantRiskSummary(
        int merchantID,
        String merchantName,
        long flagCount,
        double maxRiskScore
) {
}
