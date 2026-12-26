package com.fraudshield;

import com.fraudshield.dao.FraudAnalyticsService;
import com.fraudshield.dao.FraudShieldServiceImpl;
import com.fraudshield.dao.IFraudShieldService;
import com.fraudshield.dao.InMemoryFraudShieldService;
import com.fraudshield.dao.MerchantRiskSnapshot;
import com.fraudshield.dao.MerchantRiskSummary;
import com.fraudshield.entity.Card;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Merchant;
import com.fraudshield.entity.Transaction;
import com.fraudshield.exception.CardNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Analytics (TC07), Mockito service/DAO mocking (TC08), and sweep tests.
 */
@ExtendWith(MockitoExtension.class)
class FraudAnalyticsAndServiceMockTest {

    private final FraudAnalyticsService analytics = new FraudAnalyticsService();

    @Mock
    private IFraudShieldService mockService;

    @Mock
    private Connection mockConnection;

    @Mock
    private PreparedStatement mockPreparedStatement;

    @Test
    @DisplayName("TC07a: getCardsExceedingVelocity returns only cards above maxPerWindow")
    void tc07_cardsExceedingVelocityNormalAndEmpty() {
        Card c1 = new Card(1, 1, "XXXX-1001", "Active");
        Card c2 = new Card(2, 2, "XXXX-2001", "Active");
        LocalDateTime now = LocalDateTime.now();

        Map<Integer, List<LocalDateTime>> times = Map.of(
                1, List.of(now.minusSeconds(10), now.minusSeconds(20), now.minusSeconds(30)),
                2, List.of(now.minusSeconds(5))
        );

        List<Card> result = analytics.getCardsExceedingVelocity(List.of(c1, c2), times, 2, Duration.ofSeconds(60), now);
        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getCardID());

        assertTrue(analytics.getCardsExceedingVelocity(List.of(), times, 2, Duration.ofSeconds(60), now).isEmpty());
    }

    @Test
    @DisplayName("TC07b: getTopRiskMerchants handles normal data, empty list, and topN larger than data")
    void tc07_topRiskMerchantsEdgeCases() {
        List<Merchant> merchants = List.of(
                new Merchant(1, "Alpha", "Retail"),
                new Merchant(2, "Beta", "Financial")
        );
        List<Transaction> txns = List.of(
                new Transaction(10L, 1, 1, new BigDecimal("100.00"), LocalDateTime.now(), "Flagged"),
                new Transaction(11L, 1, 2, new BigDecimal("200.00"), LocalDateTime.now(), "Flagged"),
                new Transaction(12L, 1, 2, new BigDecimal("300.00"), LocalDateTime.now(), "Flagged")
        );
        List<FraudFlag> flags = List.of(
                new FraudFlag(1, 10L, 65.0, "High amount", LocalDateTime.now(), "Pending"),
                new FraudFlag(2, 11L, 88.0, "Velocity", LocalDateTime.now(), "Pending"),
                new FraudFlag(3, 12L, 92.0, "Velocity", LocalDateTime.now(), "Pending")
        );

        List<MerchantRiskSummary> top5 = analytics.getTopRiskMerchants(merchants, flags, txns, 5);
        assertEquals(2, top5.size());
        assertEquals(2, top5.get(0).merchantID());
        assertEquals(2, top5.get(0).flagCount());

        assertTrue(analytics.getTopRiskMerchants(List.of(), flags, txns, 3).isEmpty());
        assertTrue(analytics.getTopRiskMerchants(merchants, List.of(), txns, 3).isEmpty());
    }

    @Test
    @DisplayName("TC08: Block a card through IFraudShieldService with mock verification")
    void tc08_blockCardWithMockedService() throws Exception {
        doNothing().when(mockService).blockCard(101, "Suspected compromise");

        mockService.blockCard(101, "Suspected compromise");

        verify(mockService, times(1)).blockCard(101, "Suspected compromise");
    }

    @Test
    @DisplayName("TC08b: FraudShieldServiceImpl.blockCard throws CardNotFoundException when 0 rows updated")
    void jdbcBlockCardThrowsWhenNoRowsUpdated() throws Exception {
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeUpdate()).thenReturn(0);

        FraudShieldServiceImpl jdbcService = new FraudShieldServiceImpl(mockConnection);
        assertThrows(CardNotFoundException.class, () -> jdbcService.blockCard(777, "Test"));
        verify(mockPreparedStatement).setString(1, "Blocked");
        verify(mockPreparedStatement).setInt(2, 777);
    }

    @Test
    @DisplayName("TC08c: FraudShieldServiceImpl.blockCard succeeds when 1 row updated")
    void jdbcBlockCardSucceedsWhenRowUpdated() throws Exception {
        when(mockConnection.prepareStatement(anyString())).thenReturn(mockPreparedStatement);
        when(mockPreparedStatement.executeUpdate()).thenReturn(1);

        FraudShieldServiceImpl jdbcService = new FraudShieldServiceImpl(mockConnection);
        assertDoesNotThrow(() -> jdbcService.blockCard(101, "Confirmed fraud"));
        verify(mockPreparedStatement, times(1)).executeUpdate();
    }

    @Test
    void getTransactionsByStatusFiltersCorrectly() {
        List<Transaction> txns = List.of(
                new Transaction(1L, 1, 1, new BigDecimal("50.00"), LocalDateTime.now(), "Approved"),
                new Transaction(2L, 1, 1, new BigDecimal("50.00"), LocalDateTime.now(), "Flagged")
        );
        List<Transaction> flagged = analytics.getTransactionsByStatus(txns, "Flagged");
        assertEquals(1, flagged.size());
        assertEquals(2L, flagged.get(0).getTransactionID());
    }

    @Test
    void getFlagCountByReasonGroupsCorrectly() {
        List<FraudFlag> flags = List.of(
                new FraudFlag(1, 1L, 70.0, "Velocity", LocalDateTime.now(), "Pending"),
                new FraudFlag(2, 2L, 80.0, "Velocity", LocalDateTime.now(), "Pending"),
                new FraudFlag(3, 3L, 60.0, "High Amount", LocalDateTime.now(), "Pending")
        );
        Map<String, Long> counts = analytics.getFlagCountByReason(flags);
        assertEquals(2L, counts.get("Velocity"));
        assertEquals(1L, counts.get("High Amount"));
    }

    @Test
    void scheduledTimeoutSweepEscalatesOldPendingFlags() throws Exception {
        InMemoryFraudShieldService mem = new InMemoryFraudShieldService();
        mem.registerCard(new Card(1, 1, "XXXX-1001", "Active"));
        Transaction tx = mem.recordTransaction(1, 1, new BigDecimal("2600.00"), LocalDateTime.now().minusMinutes(10));
        FraudFlag flag = mem.flagTransaction(tx.getTransactionID(), 70.0, "High amount");
        flag.setFlaggedAt(LocalDateTime.now().minusMinutes(5));

        int escalated = mem.escalateTimedOutFlags(Duration.ofMinutes(1), LocalDateTime.now());
        assertEquals(1, escalated);
        assertEquals("Escalated", flag.getReviewStatus());
    }

    @Test
    void merchantRiskSnapshotCalculatesTotalsAndAverage() throws Exception {
        InMemoryFraudShieldService mem = new InMemoryFraudShieldService();
        mem.registerMerchant(new Merchant(5, "QuickPay", "Digital"));
        mem.registerCard(new Card(1, 1, "XXXX-1001", "Active"));
        Transaction tx = mem.recordTransaction(1, 5, new BigDecimal("3000.00"), LocalDateTime.now());
        mem.flagTransaction(tx.getTransactionID(), 75.0, "High amount");

        MerchantRiskSnapshot snapshot = mem.getMerchantRiskSnapshot(5);
        assertEquals("QuickPay", snapshot.merchantName());
        assertEquals(1L, snapshot.totalTransactions());
        assertEquals(1L, snapshot.flaggedTransactions());
        assertEquals(75.0, snapshot.averageRiskScore());
    }
}
