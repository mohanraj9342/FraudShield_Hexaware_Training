package com.fraudshield.dao;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Merchant;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

/**
 * Thread-safe in-memory implementation of IFraudShieldService for Sprint 3 pipeline execution.
 */
public class InMemoryFraudShieldService implements IFraudShieldService {

    public static final int DEFAULT_MAX_TX_PER_WINDOW = 5;
    public static final Duration DEFAULT_VELOCITY_WINDOW = Duration.ofSeconds(60);
    public static final double GRAY_ZONE_THRESHOLD = 55.0;
    public static final double AUTO_BLOCK_THRESHOLD = 85.0;
    public static final long DORMANT_DAYS = 90;

    private final Map<Integer, Card> cards = new ConcurrentHashMap<>();
    private final Map<Integer, Merchant> merchants = new ConcurrentHashMap<>();
    private final Map<Long, Transaction> transactions = new ConcurrentHashMap<>();
    private final Map<Integer, FraudFlag> flags = new ConcurrentHashMap<>();
    private final Map<Integer, Deque<LocalDateTime>> velocityWindows = new ConcurrentHashMap<>();
    private final Map<Integer, LocalDateTime> lastCardActivity = new ConcurrentHashMap<>();

    private final AtomicLong txSequence = new AtomicLong(1);
    private final AtomicInteger flagSequence = new AtomicInteger(1);

    private final int maxTxPerWindow;
    private final Duration velocityWindow;
    private BiConsumer<Card, FraudFlag> autoBlockListener;

    public InMemoryFraudShieldService() {
        this(DEFAULT_MAX_TX_PER_WINDOW, DEFAULT_VELOCITY_WINDOW);
    }

    public InMemoryFraudShieldService(int maxTxPerWindow, Duration velocityWindow) {
        this.maxTxPerWindow = maxTxPerWindow;
        this.velocityWindow = velocityWindow;
    }

    public void setAutoBlockListener(BiConsumer<Card, FraudFlag> autoBlockListener) {
        this.autoBlockListener = autoBlockListener;
    }

    public void registerMerchant(Merchant merchant) {
        if (merchant == null) {
            throw new IllegalArgumentException("Merchant must not be null.");
        }
        merchants.put(merchant.getMerchantID(), merchant);
    }

    @Override
    public void registerCard(Card card) {
        if (card == null) {
            throw new IllegalArgumentException("Card must not be null.");
        }
        cards.put(card.getCardID(), card);
        velocityWindows.computeIfAbsent(card.getCardID(), id -> new ArrayDeque<>());
    }

    @Override
    public void blockCard(int cardId, String reason) throws CardNotFoundException {
        Card card = requireCard(cardId);
        synchronized (card) {
            card.setStatus("Blocked");
        }
    }

    @Override
    public void unblockCard(int cardId) throws CardNotFoundException {
        Card card = requireCard(cardId);
        synchronized (card) {
            card.setStatus("Active");
        }
    }

    @Override
    public Transaction recordTransaction(int cardId, int merchantId, BigDecimal amount, LocalDateTime occurredAt)
            throws CardNotFoundException, CardBlockedException {
        Card card = requireCard(cardId);
        synchronized (card) {
            if ("Blocked".equalsIgnoreCase(card.getStatus())) {
                throw new CardBlockedException("Card " + cardId + " is currently Blocked.");
            }
        }
        long txId = txSequence.getAndIncrement();
        Transaction tx = new Transaction(txId, cardId, merchantId, amount, occurredAt, "Pending");
        transactions.put(txId, tx);

        Deque<LocalDateTime> windowDeque = velocityWindows.computeIfAbsent(cardId, id -> new ArrayDeque<>());
        LocalDateTime cutoff = occurredAt.minus(velocityWindow);
        synchronized (windowDeque) {
            windowDeque.addLast(occurredAt);
            while (!windowDeque.isEmpty() && windowDeque.peekFirst().isBefore(cutoff)) {
                windowDeque.pollFirst();
            }
        }
        lastCardActivity.merge(cardId, occurredAt, (oldTs, newTs) -> newTs.isAfter(oldTs) ? newTs : oldTs);
        return tx;
    }

    @Override
    public double evaluateRisk(long transactionId) {
        Transaction tx = transactions.get(transactionId);
        if (tx == null) {
            throw new IllegalArgumentException("Transaction not found: " + transactionId);
        }

        double score = 10.0;
        BigDecimal amt = tx.getAmount();
        if (amt.compareTo(new BigDecimal("5000.00")) >= 0) {
            score += 45.0;
        } else if (amt.compareTo(new BigDecimal("2500.00")) >= 0) {
            score += 30.0;
        } else if (amt.compareTo(new BigDecimal("1000.00")) >= 0) {
            score += 15.0;
        }

        Deque<LocalDateTime> windowDeque = velocityWindows.get(tx.getCardID());
        int windowCount = 0;
        if (windowDeque != null) {
            LocalDateTime cutoff = tx.getOccurredAt().minus(velocityWindow);
            synchronized (windowDeque) {
                for (LocalDateTime ts : windowDeque) {
                    if (!ts.isBefore(cutoff) && !ts.isAfter(tx.getOccurredAt())) {
                        windowCount++;
                    }
                }
            }
        }
        if (windowCount > maxTxPerWindow) {
            score += 55.0;
        } else if (windowCount >= maxTxPerWindow) {
            score += 20.0;
        }

        return Math.min(100.0, score);
    }

    @Override
    public FraudFlag flagTransaction(long transactionId, double score, String reason) {
        Transaction tx = transactions.get(transactionId);
        if (tx == null) {
            throw new IllegalArgumentException("Transaction not found: " + transactionId);
        }
        tx.setStatus("Flagged");
        int flagId = flagSequence.getAndIncrement();
        FraudFlag flag = new FraudFlag(flagId, transactionId, score, reason, LocalDateTime.now(), "Pending");
        flags.put(flagId, flag);
        return flag;
    }

    @Override
    public void reviewFlag(int flagId, boolean approve, String analystId) {
        FraudFlag flag = flags.get(flagId);
        if (flag == null) {
            throw new IllegalArgumentException("FraudFlag not found: " + flagId);
        }
        flag.setReviewStatus(approve ? "Approved" : "Rejected");
    }

    @Override
    public MerchantRiskSnapshot getMerchantRiskSnapshot(int merchantId) {
        Merchant merchant = merchants.get(merchantId);
        String name = merchant != null ? merchant.getMerchantName() : "Merchant-" + merchantId;

        List<Long> merchantTxIds = new ArrayList<>();
        for (Transaction tx : transactions.values()) {
            if (tx.getMerchantID() == merchantId) {
                merchantTxIds.add(tx.getTransactionID());
            }
        }

        long flaggedCount = 0;
        double scoreSum = 0.0;
        for (FraudFlag flag : flags.values()) {
            if (merchantTxIds.contains(flag.getTransactionID())) {
                flaggedCount++;
                scoreSum += flag.getRiskScore();
            }
        }

        double avgScore = flaggedCount == 0 ? 0.0 : Math.round((scoreSum / flaggedCount) * 100.0) / 100.0;
        return new MerchantRiskSnapshot(merchantId, name, merchantTxIds.size(), flaggedCount, avgScore, Instant.now());
    }

    /**
     * Evaluates a recorded transaction and automatically flags or blocks when thresholds are crossed.
     */
    public double scoreAndEnforce(Transaction tx) throws CardNotFoundException {
        double score = evaluateRisk(tx.getTransactionID());
        if (score >= AUTO_BLOCK_THRESHOLD) {
            FraudFlag flag = flagTransaction(tx.getTransactionID(), score, "Auto-block threshold exceeded");
            blockCard(tx.getCardID(), "Auto-blocked at risk score " + score);
            tx.setStatus("Blocked");
            if (autoBlockListener != null) {
                autoBlockListener.accept(cards.get(tx.getCardID()), flag);
            }
        } else if (score >= GRAY_ZONE_THRESHOLD) {
            flagTransaction(tx.getTransactionID(), score, "Gray-zone velocity or high-amount alert");
        } else {
            tx.setStatus("Approved");
        }
        return score;
    }

    public boolean isDormantCard(int cardId, LocalDateTime asOf) throws CardNotFoundException {
        requireCard(cardId);
        LocalDateTime last = lastCardActivity.get(cardId);
        if (last == null) {
            return true;
        }
        return Duration.between(last, asOf).toDays() >= DORMANT_DAYS;
    }

    public int escalateTimedOutFlags(Duration sla, LocalDateTime now) {
        LocalDateTime cutoff = now.minus(sla);
        int escalated = 0;
        for (FraudFlag flag : flags.values()) {
            if ("Pending".equals(flag.getReviewStatus()) && flag.getFlaggedAt().isBefore(cutoff)) {
                flag.setReviewStatus("Escalated");
                escalated++;
            }
        }
        return escalated;
    }

    public Collection<Merchant> getAllMerchants() {
        return merchants.values();
    }

    public List<Transaction> getAllTransactions() {
        return new ArrayList<>(transactions.values());
    }

    public List<FraudFlag> getAllFlags() {
        return new ArrayList<>(flags.values());
    }

    private Card requireCard(int cardId) throws CardNotFoundException {
        Card card = cards.get(cardId);
        if (card == null) {
            throw new CardNotFoundException("Card not found: " + cardId);
        }
        return card;
    }
}
