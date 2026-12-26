package com.fraudshield;

import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.entity.Card;
import com.fraudshield.entity.Merchant;
import com.fraudshield.main.TransactionPipeline;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end latency benchmark test (TC10): 500 tx/sec for 30s with decision latency < 2s.
 */
class PipelineLatencyBenchmarkTest {

    @Test
    @DisplayName("TC10: 500 transactions/sec for 30 seconds keeps decision latency under 2 seconds")
    void tc10_sustained500TxPerSecUnderTwoSeconds() throws Exception {
        InMemoryFraudShieldService service = new InMemoryFraudShieldService(1000, java.time.Duration.ofSeconds(60));
        for (int m = 1; m <= 20; m++) {
            service.registerMerchant(new Merchant(m, "Merchant-" + m, "Retail"));
        }
        for (int c = 1; c <= 100; c++) {
            service.registerCard(new Card(c, c, "XXXX-XXXX-XXXX-" + (1000 + c), "Active"));
        }

        TransactionPipeline pipeline = new TransactionPipeline(service, 4096, 8);
        pipeline.startWorkers(8);

        int durationSeconds = 30;
        int txPerBatch50Ms = 25; // 25 every 50ms = 500 tx/sec
        int totalBatches = durationSeconds * 20;
        AtomicInteger batchesSent = new AtomicInteger(0);

        // Use a dedicated reflection/queue feeder via virtual threads at 500 tx/sec
        var queueField = TransactionPipeline.class.getDeclaredField("queue");
        queueField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var queue = (java.util.concurrent.BlockingQueue<TransactionPipeline.SimulatedTxEvent>) queueField.get(pipeline);

        ScheduledExecutorService feeder = Executors.newSingleThreadScheduledExecutor();
        feeder.scheduleAtFixedRate(() -> {
            int batch = batchesSent.incrementAndGet();
            if (batch > totalBatches) {
                return;
            }
            for (int i = 0; i < txPerBatch50Ms; i++) {
                int cardId = ((batch * txPerBatch50Ms + i) % 100) + 1;
                int merchantId = (i % 20) + 1;
                queue.offer(new TransactionPipeline.SimulatedTxEvent(
                        cardId, merchantId, new BigDecimal("75.00"), LocalDateTime.now()));
            }
        }, 0, 50, TimeUnit.MILLISECONDS);

        while (batchesSent.get() < totalBatches) {
            Thread.sleep(200);
        }
        feeder.shutdown();
        feeder.awaitTermination(5, TimeUnit.SECONDS);
        pipeline.stopAndAwait(new ArrayList<>());

        int totalProcessed = pipeline.getProcessedCount();
        long maxLatency = pipeline.getMaxLatencyMillis();
        System.out.println("TC10 Processed: " + totalProcessed + " | Max Latency: " + maxLatency + " ms");

        assertTrue(totalProcessed >= 14500, "Expected ~15,000 processed txns, got " + totalProcessed);
        assertTrue(maxLatency < 2000, "Expected max decision latency < 2000ms, got " + maxLatency + "ms");
    }
}
