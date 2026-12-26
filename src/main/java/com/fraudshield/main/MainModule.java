package com.fraudshield.main;

import com.fraudshield.dao.FraudShieldServiceImpl;
import com.fraudshield.dao.IFraudShieldService;
import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.dao.MerchantRiskSnapshot;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * Menu-driven console application (FraudShieldApp) with live risk dashboard (Sprint 4 - S4-T5, S4-T6).
 */
public class MainModule {

    private final InMemoryFraudShieldService streamService;
    private final IFraudShieldService activeService;
    private final TransactionPipeline pipeline;
    private final AlertFanOutService alertFanOut;
    private final ReviewTimeoutSweep sweep;
    private final Instant startedAt;
    private final boolean jdbcConnected;
    private final List<Integer> trackedMerchants;

    public MainModule(boolean useJdbc) {
        this.streamService = new InMemoryFraudShieldService();
        this.alertFanOut = new AlertFanOutService();
        this.sweep = new ReviewTimeoutSweep();
        this.startedAt = Instant.now();
        this.trackedMerchants = new ArrayList<>();
        this.streamService.setAutoBlockListener(alertFanOut::notifyAutoBlock);

        IFraudShieldService resolvedService = this.streamService;
        boolean connected = false;
        if (useJdbc) {
            try {
                resolvedService = new FraudShieldServiceImpl();
                connected = true;
            } catch (RuntimeException ex) {
                System.out.println("[Info] Database unavailable (" + ex.getMessage() + "). Running in-memory mode.");
            }
        }
        this.activeService = resolvedService;
        this.jdbcConnected = connected;

        seedInitialData();
        this.pipeline = new TransactionPipeline(streamService, 1024, 4);
    }

    private void seedInitialData() {
        for (int m = 1; m <= 10; m++) {
            streamService.registerMerchant(new Merchant(m, "Merchant-" + m, m % 2 == 0 ? "Electronics" : "Retail"));
            trackedMerchants.add(m);
        }
        for (int c = 1; c <= 12; c++) {
            streamService.registerCard(new Card(c, c, "XXXX-XXXX-XXXX-" + (1000 + c), "Active"));
        }
    }

    public void runConsoleApp() {
        pipeline.startWorkers(4);
        List<Integer> cardIds = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        List<Thread> producers = pipeline.startSimulatedProducers(trackedMerchants, cardIds, 4, 25);
        sweep.start(streamService, Duration.ofMinutes(1), 2000);

        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printLiveDashboard();
                printMenu();
                System.out.print("Select option: ");
                String choice = scanner.nextLine().trim();

                try {
                    switch (choice) {
                        case "1" -> { /* Dashboard refreshes automatically on loop */ }
                        case "2" -> handleReviewFlag(scanner);
                        case "3" -> handleRegisterCard(scanner);
                        case "4" -> handleBlockOrUnblock(scanner);
                        case "5" -> handleManualTransaction(scanner);
                        case "6" -> handleMerchantSnapshot(scanner);
                        case "7" -> DomainModelDemo.main(new String[0]);
                        case "0" -> running = false;
                        default -> System.out.println("[Warn] Invalid option. Enter 0-7.");
                    }
                } catch (CardNotFoundException | CardBlockedException | IllegalArgumentException ex) {
                    System.out.println("[Handled Error] " + ex.getMessage());
                }
            }
        } finally {
            try {
                pipeline.stopAndAwait(producers);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
            }
            sweep.close();
            alertFanOut.close();
        }
        System.out.println("FraudShieldApp stopped cleanly.");
    }

    private void printLiveDashboard() {
        long elapsedSec = Math.max(1, Duration.between(startedAt, Instant.now()).getSeconds());
        double txPerSec = Math.round((pipeline.getProcessedCount() / (double) elapsedSec) * 100.0) / 100.0;

        System.out.println("\n============================================================");
        System.out.println(" FRAUDSHIELD LIVE CONSOLE DASHBOARD (" + (jdbcConnected ? "JDBC/MySQL" : "In-Memory") + ")");
        System.out.println("============================================================");
        System.out.println("Throughput: " + pipeline.getProcessedCount() + " txns scored | "
                + txPerSec + " tx/sec | Avg latency: " + pipeline.getAverageLatencyMillis() + " ms");

        System.out.println("\n--- Live Per-Merchant Risk Snapshot (Top 5) ---");
        List<MerchantRiskSnapshot> snapshots = pipeline.aggregateAllMerchantsConcurrently(trackedMerchants.subList(0, 5));
        for (MerchantRiskSnapshot s : snapshots) {
            System.out.printf("  Merchant %-2d (%-11s) | Tx: %-4d | Flagged: %-3d | Avg Score: %.2f%n",
                    s.merchantID(), s.merchantName(), s.totalTransactions(), s.flaggedTransactions(), s.averageRiskScore());
        }

        System.out.println("\n--- 5 Most Recent Fraud Flags ---");
        List<FraudFlag> recentFlags = streamService.getAllFlags().stream()
                .sorted(Comparator.comparingInt(FraudFlag::getFlagID).reversed())
                .limit(5)
                .toList();
        if (recentFlags.isEmpty()) {
            System.out.println("  (No flags raised yet)");
        } else {
            LocalDateTime now = LocalDateTime.now();
            for (FraudFlag f : recentFlags) {
                long pendingSec = Math.max(0, Duration.between(f.getFlaggedAt(), now).getSeconds());
                System.out.printf("  Flag #%-3d | Tx #%-4d | Score: %-5.1f | Status: %-9s | Pending: %ds | %s%n",
                        f.getFlagID(), f.getTransactionID(), f.getRiskScore(), f.getReviewStatus(), pendingSec, f.getReason());
            }
        }
    }

    private void printMenu() {
        System.out.println("\n--- Menu ---");
        System.out.println("1. Refresh Dashboard");
        System.out.println("2. Approve / Reject Pending Fraud Flag");
        System.out.println("3. Register New Card");
        System.out.println("4. Block / Unblock Card");
        System.out.println("5. Record & Score Manual Transaction");
        System.out.println("6. View Merchant Risk Snapshot");
        System.out.println("7. Run OOP Domain Demo");
        System.out.println("0. Exit");
    }

    private void handleReviewFlag(Scanner scanner) {
        int flagId = readInt(scanner, "Enter Flag ID: ");
        System.out.print("Confirm fraud? (y = Approve / n = Reject): ");
        boolean approve = scanner.nextLine().trim().equalsIgnoreCase("y");
        System.out.print("Analyst ID: ");
        String analystId = scanner.nextLine().trim();
        activeService.reviewFlag(flagId, approve, analystId.isEmpty() ? "analyst-1" : analystId);
        System.out.println("Flag #" + flagId + " updated to " + (approve ? "Approved" : "Rejected") + ".");
    }

    private void handleRegisterCard(Scanner scanner) {
        int cardId = readInt(scanner, "Enter Card ID: ");
        int customerId = readInt(scanner, "Enter Customer ID: ");
        System.out.print("Enter Masked Card Number (e.g. XXXX-XXXX-XXXX-9999): ");
        String masked = scanner.nextLine().trim();
        Card card = new Card(cardId, customerId, masked, "Active");
        activeService.registerCard(card);
        System.out.println("Registered " + card);
    }

    private void handleBlockOrUnblock(Scanner scanner) throws CardNotFoundException {
        int cardId = readInt(scanner, "Enter Card ID: ");
        System.out.print("Action (b = Block / u = Unblock): ");
        String action = scanner.nextLine().trim().toLowerCase();
        if ("b".equals(action)) {
            System.out.print("Reason: ");
            String reason = scanner.nextLine().trim();
            activeService.blockCard(cardId, reason.isEmpty() ? "Manual block" : reason);
            System.out.println("Card #" + cardId + " blocked.");
        } else if ("u".equals(action)) {
            activeService.unblockCard(cardId);
            System.out.println("Card #" + cardId + " unblocked.");
        } else {
            System.out.println("[Warn] Unknown action. Use 'b' or 'u'.");
        }
    }

    private void handleManualTransaction(Scanner scanner) throws CardNotFoundException, CardBlockedException {
        int cardId = readInt(scanner, "Enter Card ID: ");
        int merchantId = readInt(scanner, "Enter Merchant ID: ");
        System.out.print("Enter Amount: ");
        BigDecimal amount = new BigDecimal(scanner.nextLine().trim());
        Transaction tx = activeService.recordTransaction(cardId, merchantId, amount, LocalDateTime.now());
        double score = activeService.evaluateRisk(tx.getTransactionID());
        System.out.println("Recorded Tx #" + tx.getTransactionID() + " | Risk Score: " + score);
        if (score >= InMemoryFraudShieldService.GRAY_ZONE_THRESHOLD) {
            FraudFlag flag = activeService.flagTransaction(tx.getTransactionID(), score, "Manual console threshold alert");
            System.out.println("Raised " + flag);
        }
    }

    private void handleMerchantSnapshot(Scanner scanner) {
        int merchantId = readInt(scanner, "Enter Merchant ID: ");
        MerchantRiskSnapshot snapshot = activeService.getMerchantRiskSnapshot(merchantId);
        System.out.println("Snapshot: " + snapshot);
    }

    private int readInt(Scanner scanner, String prompt) {
        System.out.print(prompt);
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Please enter a valid integer.");
        }
    }

    public static void main(String[] args) {
        boolean tryJdbc = args.length == 0 || !"--in-memory".equalsIgnoreCase(args[0]);
        new MainModule(tryJdbc).runConsoleApp();
    }
}
