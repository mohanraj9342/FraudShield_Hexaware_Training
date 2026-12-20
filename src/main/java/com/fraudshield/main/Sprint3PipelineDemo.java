package com.fraudshield.main;

import com.fraudshield.dao.FraudAnalyticsService;
import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.dao.MerchantRiskSnapshot;
import com.fraudshield.dao.MerchantRiskSummary;
import com.fraudshield.entity.Card;
import com.fraudshield.entity.Merchant;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Runnable Sprint 3 demonstration covering services, custom exceptions,
 * simulated virtual-thread stream, scheduled sweep, concurrent aggregation, and analytics.
 */
public class Sprint3PipelineDemo {

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== FraudShield Sprint 3 Real-Time Pipeline Demo ===");

        InMemoryFraudShieldService service = new InMemoryFraudShieldService();
        FraudAnalyticsService analytics = new FraudAnalyticsService();

        try (AlertFanOutService alertFanOut = new AlertFanOutService();
             ReviewTimeoutSweep sweep = new ReviewTimeoutSweep()) {

            service.setAutoBlockListener((card, flag) -> alertFanOut.notifyAutoBlock(card, flag));

            List<Integer> merchantIds = new ArrayList<>();
            for (int m = 1; m <= 200; m++) {
                service.registerMerchant(new Merchant(m, "Merchant-" + m, m % 2 == 0 ? "Electronics" : "Retail"));
                merchantIds.add(m);
            }

            List<Integer> cardIds = new ArrayList<>();
            for (int c = 1; c <= 15; c++) {
                service.registerCard(new Card(c, c, "XXXX-XXXX-XXXX-" + (1000 + c), "Active"));
                cardIds.add(c);
            }

            // Seed one gray-zone flag in the past to verify scheduled SLA sweep
            try {
                var oldTx = service.recordTransaction(2, 5, new BigDecimal("2600.00"), LocalDateTime.now().minusMinutes(5));
                var oldFlag = service.flagTransaction(oldTx.getTransactionID(), 65.0, "High single transaction");
                oldFlag.setFlaggedAt(LocalDateTime.now().minusMinutes(5));
            } catch (CardNotFoundException | CardBlockedException e) {
                System.err.println("Setup error: " + e.getMessage());
            }

            sweep.start(service, Duration.ofMinutes(1), 250);

            TransactionPipeline pipeline = new TransactionPipeline(service, 1024, 4);
            pipeline.startWorkers(4);

            List<Integer> activeProducerMerchants = merchantIds.subList(0, 10);
            List<Thread> producers = pipeline.startSimulatedProducers(activeProducerMerchants, cardIds, 4, 15);
            pipeline.stopAndAwait(producers);

            Thread.sleep(350);

            System.out.println("\n--- Pipeline Metrics ---");
            System.out.println("Processed transactions: " + pipeline.getProcessedCount());
            System.out.println("Rejected (blocked card): " + pipeline.getBlockedRejectedCount());
            System.out.println("Flags raised: " + service.getAllFlags().size());
            System.out.println("Auto-block fan-out notifications sent: " + alertFanOut.getNotificationsSent());
            System.out.println("Flags escalated by scheduled sweep: " + sweep.getTotalEscalated());
            System.out.println("Avg latency (ms): " + pipeline.getAverageLatencyMillis());
            System.out.println("Max latency (ms): " + pipeline.getMaxLatencyMillis());

            // Concurrent Merchant Risk Aggregation across 200 merchants
            Instant aggStart = Instant.now();
            List<MerchantRiskSnapshot> snapshots = pipeline.aggregateAllMerchantsConcurrently(merchantIds);
            Instant aggEnd = Instant.now();
            System.out.println("\n--- Concurrent Merchant Risk Aggregation (200 Merchants) ---");
            System.out.println("Started: " + aggStart + " | Finished: " + aggEnd
                    + " | Elapsed: " + Duration.between(aggStart, aggEnd).toMillis() + " ms"
                    + " | Snapshots: " + snapshots.size());

            // In-memory analytics
            System.out.println("\n--- In-Memory Analytics ---");
            System.out.println("Approved txns: " + analytics.getTransactionsByStatus(service.getAllTransactions(), "Approved").size());
            System.out.println("Flag counts by reason: " + analytics.getFlagCountByReason(service.getAllFlags()));
            List<MerchantRiskSummary> topMerchants = analytics.getTopRiskMerchants(
                    new ArrayList<>(service.getAllMerchants()),
                    service.getAllFlags(),
                    service.getAllTransactions(),
                    3
            );
            System.out.println("Top risk merchants: " + topMerchants);

            // Custom exception checks
            System.out.println("\n--- Custom Exception Checks ---");
            try {
                service.recordTransaction(9999, 1, new BigDecimal("50.00"), LocalDateTime.now());
            } catch (CardNotFoundException | CardBlockedException ex) {
                System.out.println("Caught expected exception: " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }

            try {
                service.recordTransaction(4, 1, new BigDecimal("50.00"), LocalDateTime.now());
            } catch (CardNotFoundException | CardBlockedException ex) {
                System.out.println("Caught expected exception: " + ex.getClass().getSimpleName() + " - " + ex.getMessage());
            }
        }

        System.out.println("\n=== Sprint 3 Demo Completed Successfully ===");
    }
}
