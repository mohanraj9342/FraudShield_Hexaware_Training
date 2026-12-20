package com.fraudshield.dao;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Merchant;
import com.fraudshield.entity.Transaction;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Collection- and stream-based in-memory analytics for FraudShield (Sprint 3 - S3-T3).
 */
public class FraudAnalyticsService {

    public List<Transaction> getTransactionsByStatus(List<Transaction> txns, String status) {
        if (txns == null || txns.isEmpty() || status == null || status.isBlank()) {
            return List.of();
        }
        String target = status.trim();
        return txns.stream()
                .filter(Objects::nonNull)
                .filter(t -> target.equalsIgnoreCase(t.getStatus()))
                .toList();
    }

    public Map<String, Long> getFlagCountByReason(List<FraudFlag> flags) {
        if (flags == null || flags.isEmpty()) {
            return Collections.emptyMap();
        }
        return flags.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(FraudFlag::getReason, Collectors.counting()));
    }

    public List<Card> getCardsExceedingVelocity(
            List<Card> cards,
            Map<Integer, List<LocalDateTime>> recentTxnTimes,
            int maxPerWindow,
            Duration window) {
        return getCardsExceedingVelocity(cards, recentTxnTimes, maxPerWindow, window, LocalDateTime.now());
    }

    public List<Card> getCardsExceedingVelocity(
            List<Card> cards,
            Map<Integer, List<LocalDateTime>> recentTxnTimes,
            int maxPerWindow,
            Duration window,
            LocalDateTime referenceTime) {
        if (cards == null || cards.isEmpty() || recentTxnTimes == null || recentTxnTimes.isEmpty()
                || window == null || referenceTime == null) {
            return List.of();
        }
        LocalDateTime cutoff = referenceTime.minus(window);
        return cards.stream()
                .filter(Objects::nonNull)
                .filter(card -> {
                    List<LocalDateTime> times = recentTxnTimes.getOrDefault(card.getCardID(), List.of());
                    long inWindow = times.stream()
                            .filter(Objects::nonNull)
                            .filter(ts -> !ts.isBefore(cutoff) && !ts.isAfter(referenceTime))
                            .count();
                    return inWindow > maxPerWindow;
                })
                .toList();
    }

    public List<MerchantRiskSummary> getTopRiskMerchants(
            List<Merchant> merchants,
            List<FraudFlag> flags,
            List<Transaction> txns,
            int topN) {
        if (merchants == null || merchants.isEmpty() || flags == null || flags.isEmpty()
                || txns == null || txns.isEmpty() || topN <= 0) {
            return List.of();
        }

        Map<Long, Integer> txToMerchant = txns.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        Transaction::getTransactionID,
                        Transaction::getMerchantID,
                        (first, second) -> first
                ));

        Map<Integer, List<FraudFlag>> flagsByMerchant = flags.stream()
                .filter(Objects::nonNull)
                .filter(f -> txToMerchant.containsKey(f.getTransactionID()))
                .collect(Collectors.groupingBy(f -> txToMerchant.get(f.getTransactionID())));

        return merchants.stream()
                .filter(Objects::nonNull)
                .filter(m -> flagsByMerchant.containsKey(m.getMerchantID()))
                .map(m -> {
                    List<FraudFlag> mFlags = flagsByMerchant.get(m.getMerchantID());
                    double maxScore = mFlags.stream()
                            .mapToDouble(FraudFlag::getRiskScore)
                            .max()
                            .orElse(0.0);
                    return new MerchantRiskSummary(m.getMerchantID(), m.getMerchantName(), mFlags.size(), maxScore);
                })
                .sorted(Comparator.comparingLong(MerchantRiskSummary::flagCount).reversed()
                        .thenComparing(Comparator.comparingDouble(MerchantRiskSummary::maxRiskScore).reversed()))
                .limit(topN)
                .toList();
    }
}
