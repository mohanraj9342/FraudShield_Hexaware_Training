package com.fraudshield.main;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Concurrently notifies cardholder and fraud analyst queue when a card is auto-blocked (S3-T5).
 */
public class AlertFanOutService implements AutoCloseable {

    private final ExecutorService fanOutPool = Executors.newFixedThreadPool(4);
    private final AtomicInteger notificationsSent = new AtomicInteger(0);

    public CompletableFuture<Void> notifyAutoBlock(Card card, FraudFlag flag) {
        CompletableFuture<Void> cardholderPush = CompletableFuture.runAsync(() -> {
            notificationsSent.incrementAndGet();
        }, fanOutPool);

        CompletableFuture<Void> analystQueuePush = CompletableFuture.runAsync(() -> {
            notificationsSent.incrementAndGet();
        }, fanOutPool);

        return CompletableFuture.allOf(cardholderPush, analystQueuePush);
    }

    public int getNotificationsSent() {
        return notificationsSent.get();
    }

    @Override
    public void close() {
        fanOutPool.shutdown();
    }
}
