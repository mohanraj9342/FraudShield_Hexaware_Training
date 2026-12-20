package com.fraudshield.main;

import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.dao.MerchantRiskSnapshot;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simulated real-time transaction stream using virtual-thread producers, a bounded queue,
 * a worker pool, and concurrent merchant risk aggregation (S3-T4, S3-T5).
 */
public class TransactionPipeline {

    public record SimulatedTxEvent(int cardId, int merchantId, BigDecimal amount, LocalDateTime occurredAt) {
    }

    private final InMemoryFraudShieldService service;
    private final BlockingQueue<SimulatedTxEvent> queue;
    private final ExecutorService workerPool;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger processedCount = new AtomicInteger(0);
    private final AtomicInteger blockedRejectedCount = new AtomicInteger(0);
    private final AtomicLong maxLatencyMillis = new AtomicLong(0);
    private final AtomicLong totalLatencyMillis = new AtomicLong(0);

    public TransactionPipeline(InMemoryFraudShieldService service, int queueCapacity, int workerThreads) {
        this.service = service;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
        this.workerPool = Executors.newFixedThreadPool(workerThreads);
    }

    public void startWorkers(int workerCount) {
        running.set(true);
        for (int i = 0; i < workerCount; i++) {
            workerPool.submit(() -> {
                while (running.get() || !queue.isEmpty()) {
                    try {
                        SimulatedTxEvent event = queue.poll(50, TimeUnit.MILLISECONDS);
                        if (event == null) {
                            continue;
                        }
                        try {
                            Transaction tx = service.recordTransaction(
                                    event.cardId(), event.merchantId(), event.amount(), event.occurredAt());
                            service.scoreAndEnforce(tx);
                            long latency = Math.max(0, Duration.between(event.occurredAt(), LocalDateTime.now()).toMillis());
                            totalLatencyMillis.addAndGet(latency);
                            maxLatencyMillis.accumulateAndGet(latency, Math::max);
                            processedCount.incrementAndGet();
                        } catch (CardBlockedException | CardNotFoundException ex) {
                            blockedRejectedCount.incrementAndGet();
                        }
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
        }
    }

    public List<Thread> startSimulatedProducers(List<Integer> merchantIds, List<Integer> cardIds, int burstCardId, int eventsPerMerchant) {
        List<Thread> producers = new ArrayList<>();
        for (int idx = 0; idx < merchantIds.size(); idx++) {
            final int merchantId = merchantIds.get(idx);
            final boolean isBurstMerchant = (idx == 0);
            Thread vt = Thread.startVirtualThread(() -> {
                Random rng = new Random(merchantId * 31L);
                for (int i = 0; i < eventsPerMerchant && running.get(); i++) {
                    int cardId = (isBurstMerchant && i < 8)
                            ? burstCardId
                            : cardIds.get(rng.nextInt(cardIds.size()));
                    BigDecimal amount = (isBurstMerchant && i < 8)
                            ? new BigDecimal("3200.00")
                            : BigDecimal.valueOf(25 + rng.nextInt(450));
                    try {
                        queue.put(new SimulatedTxEvent(cardId, merchantId, amount, LocalDateTime.now()));
                        Thread.sleep(isBurstMerchant ? 15 : 40);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
            producers.add(vt);
        }
        return producers;
    }

    public List<MerchantRiskSnapshot> aggregateAllMerchantsConcurrently(List<Integer> merchantIds) {
        ExecutorService aggPool = Executors.newFixedThreadPool(8);
        try {
            List<CompletableFuture<MerchantRiskSnapshot>> futures = merchantIds.stream()
                    .map(id -> CompletableFuture.supplyAsync(() -> service.getMerchantRiskSnapshot(id), aggPool))
                    .toList();
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            return futures.stream().map(CompletableFuture::join).toList();
        } finally {
            aggPool.shutdown();
        }
    }

    public void stopAndAwait(List<Thread> producers) throws InterruptedException {
        for (Thread vt : producers) {
            vt.join(5000);
        }
        running.set(false);
        workerPool.shutdown();
        workerPool.awaitTermination(5, TimeUnit.SECONDS);
    }

    public int getProcessedCount() {
        return processedCount.get();
    }

    public int getBlockedRejectedCount() {
        return blockedRejectedCount.get();
    }

    public long getMaxLatencyMillis() {
        return maxLatencyMillis.get();
    }

    public double getAverageLatencyMillis() {
        int count = processedCount.get();
        return count == 0 ? 0.0 : Math.round((totalLatencyMillis.get() / (double) count) * 100.0) / 100.0;
    }
}
