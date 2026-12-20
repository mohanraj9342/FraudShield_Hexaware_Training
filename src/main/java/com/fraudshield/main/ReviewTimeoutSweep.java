package com.fraudshield.main;

import com.fraudshield.dao.InMemoryFraudShieldService;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Scheduled job that escalates pending fraud flags exceeding the review SLA (S3-T5).
 */
public class ReviewTimeoutSweep implements AutoCloseable {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final AtomicInteger totalEscalated = new AtomicInteger(0);

    public void start(InMemoryFraudShieldService service, Duration sla, long periodMillis) {
        scheduler.scheduleAtFixedRate(() -> {
            int count = service.escalateTimedOutFlags(sla, LocalDateTime.now());
            if (count > 0) {
                totalEscalated.addAndGet(count);
            }
        }, periodMillis, periodMillis, TimeUnit.MILLISECONDS);
    }

    public int getTotalEscalated() {
        return totalEscalated.get();
    }

    @Override
    public void close() {
        scheduler.shutdownNow();
    }
}
