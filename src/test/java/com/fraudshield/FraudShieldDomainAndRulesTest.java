package com.fraudshield;

import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.entity.Card;
import com.fraudshield.entity.CreditCard;
import com.fraudshield.entity.Customer;
import com.fraudshield.entity.DebitCard;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Merchant;
import com.fraudshield.entity.PaymentInstrument;
import com.fraudshield.entity.RiskRule;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardBlockedException;
import com.fraudshield.exception.CardNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering TC01-TC06, TC09, and entity encapsulation rules.
 */
class FraudShieldDomainAndRulesTest {

    private InMemoryFraudShieldService service;

    @BeforeEach
    void setUp() {
        service = new InMemoryFraudShieldService();
        service.registerMerchant(new Merchant(1, "Nova Electronics", "Electronics"));
        service.registerCard(new Card(1, 1, "XXXX-XXXX-XXXX-1001", "Active"));
        service.registerCard(new Card(2, 2, "XXXX-XXXX-XXXX-2001", "Blocked"));
    }

    @Test
    @DisplayName("TC01: Normal transaction produces low score and raises no fraud flag")
    void tc01_normalTransactionRaisesNoFlag() throws Exception {
        Transaction tx = service.recordTransaction(1, 1, new BigDecimal("120.00"), LocalDateTime.now());
        double score = service.scoreAndEnforce(tx);

        assertTrue(score < InMemoryFraudShieldService.GRAY_ZONE_THRESHOLD);
        assertEquals("Approved", tx.getStatus());
        assertTrue(service.getAllFlags().isEmpty());
    }

    @Test
    @DisplayName("TC02: Burst of transactions inside velocity window raises fraud flag")
    void tc02_velocityBurstRaisesFlag() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < 6; i++) {
            Transaction tx = service.recordTransaction(1, 1, new BigDecimal("1500.00"), now.plusSeconds(i));
            service.scoreAndEnforce(tx);
        }
        assertFalse(service.getAllFlags().isEmpty());
    }

    @Test
    @DisplayName("TC03: Card with no transactions for 90+ days is identified as dormant")
    void tc03_dormantCardDetection() throws Exception {
        LocalDateTime oldDate = LocalDateTime.now().minusDays(95);
        service.recordTransaction(1, 1, new BigDecimal("45.00"), oldDate);

        assertTrue(service.isDormantCard(1, LocalDateTime.now()));
    }

    @Test
    @DisplayName("TC03b: Recently active card is not dormant")
    void activeCardNotDormant() throws Exception {
        service.recordTransaction(1, 1, new BigDecimal("45.00"), LocalDateTime.now().minusDays(5));

        assertFalse(service.isDormantCard(1, LocalDateTime.now()));
    }

    @Test
    @DisplayName("TC04: Unknown card ID raises CardNotFoundException")
    void tc04_unknownCardThrowsCardNotFound() {
        CardNotFoundException ex = assertThrows(CardNotFoundException.class,
                () -> service.recordTransaction(9999, 1, new BigDecimal("50.00"), LocalDateTime.now()));
        assertTrue(ex.getMessage().contains("9999"));
    }

    @Test
    @DisplayName("TC04b: Valid card does not raise CardNotFoundException")
    void validCardDoesNotThrowCardNotFound() {
        assertDoesNotThrow(() -> service.recordTransaction(1, 1, new BigDecimal("50.00"), LocalDateTime.now()));
    }

    @Test
    @DisplayName("TC05: Blocked card raises CardBlockedException with type and message")
    void tc05_blockedCardThrowsCardBlocked() {
        CardBlockedException ex = assertThrows(CardBlockedException.class,
                () -> service.recordTransaction(2, 1, new BigDecimal("50.00"), LocalDateTime.now()));
        assertEquals("Card 2 is currently Blocked.", ex.getMessage());
    }

    @Test
    @DisplayName("TC05b: Unblocking card allows subsequent transaction without CardBlockedException")
    void unblockedCardAllowsTransaction() throws Exception {
        service.unblockCard(2);
        Transaction tx = service.recordTransaction(2, 1, new BigDecimal("75.00"), LocalDateTime.now());
        assertNotNull(tx);
    }

    @Test
    @DisplayName("TC06: Polymorphic scoring across mixed CreditCard and DebitCard list")
    void tc06_polymorphicScoringWithoutTypeBranching() {
        List<PaymentInstrument> instruments = List.of(
                new CreditCard(1, "XXXX-XXXX-XXXX-1001", new BigDecimal("10000.00")),
                new DebitCard(2, "XXXX-XXXX-XXXX-2001", new BigDecimal("2000.00"))
        );

        List<Double> scores = instruments.stream()
                .map(i -> i.calculateWeightedRisk(50.0))
                .toList();

        assertEquals(67.5, scores.get(0));
        assertEquals(52.5, scores.get(1));
        assertTrue(scores.get(0) > scores.get(1));
    }

    @ParameterizedTest(name = "TC09: {0} txns in velocity window")
    @ValueSource(ints = {4, 5, 6})
    @DisplayName("TC09: Boundary test for velocity limit (below, exact, above)")
    void tc09_velocityBoundaryTest(int txCount) throws Exception {
        LocalDateTime base = LocalDateTime.now();
        for (int i = 0; i < txCount; i++) {
            Transaction tx = service.recordTransaction(1, 1, new BigDecimal("100.00"), base.plusSeconds(i));
            service.scoreAndEnforce(tx);
        }
        if (txCount > InMemoryFraudShieldService.DEFAULT_MAX_TX_PER_WINDOW) {
            assertFalse(service.getAllFlags().isEmpty(), "Flag should be raised above max");
        } else {
            assertTrue(service.getAllFlags().isEmpty(), "No flag should be raised at or below max");
        }
    }

    @Test
    void customerRejectsInvalidEmail() {
        assertThrows(IllegalArgumentException.class, () -> new Customer(1, "Aarav", "Sharma", "invalid-email"));
    }

    @Test
    void transactionRejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new Transaction(1L, 1, 1, new BigDecimal("-10.00"), LocalDateTime.now(), "Pending"));
    }

    @Test
    void fraudFlagRejectsOutOfRangeRiskScore() {
        assertThrows(IllegalArgumentException.class,
                () -> new FraudFlag(1, 1L, 105.0, "Too high", LocalDateTime.now(), "Pending"));
    }

    @Test
    void cardRejectsInvalidStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> new Card(1, 1, "XXXX-1001", "Frozen"));
    }

    @Test
    void riskRuleRejectsNegativeThreshold() {
        assertThrows(IllegalArgumentException.class,
                () -> new RiskRule(1, "Bad Rule", new BigDecimal("-1.00"), true));
    }

    @Test
    void reviewFlagUpdatesStatusToApproved() throws Exception {
        Transaction tx = service.recordTransaction(1, 1, new BigDecimal("3000.00"), LocalDateTime.now());
        FraudFlag flag = service.flagTransaction(tx.getTransactionID(), 70.0, "High amount");
        service.reviewFlag(flag.getFlagID(), true, "analyst-01");
        assertEquals("Approved", flag.getReviewStatus());
    }
}
