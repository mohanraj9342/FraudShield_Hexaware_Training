package com.fraudshield.main;

import com.fraudshield.entity.Card;
import com.fraudshield.entity.CreditCard;
import com.fraudshield.entity.Customer;
import com.fraudshield.entity.DebitCard;
import com.fraudshield.entity.FraudFlag;
import com.fraudshield.entity.Merchant;
import com.fraudshield.entity.PaymentInstrument;
import com.fraudshield.entity.RiskRule;
import com.fraudshield.entity.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sprint 2 console demonstration of FraudShield entity model, encapsulation, and polymorphism.
 */
public class DomainModelDemo {

    public static void main(String[] args) {
        System.out.println("=== FraudShield Sprint 2 Domain Model Demo ===");

        // 1. Create core entities (no database required)
        Customer customer = new Customer(1, "Aarav", "Sharma", "aarav.sharma@meridianmail.com");
        Card card = new Card(101, customer.getCustomerID(), "XXXX-XXXX-XXXX-1001", "Active");
        Merchant merchant = new Merchant(10, "Apex Crypto Exchange", "Financial");
        Transaction tx = new Transaction(
                1001L,
                card.getCardID(),
                merchant.getMerchantID(),
                new BigDecimal("3200.00"),
                LocalDateTime.now(),
                "Pending"
        );
        RiskRule rule = new RiskRule(1, "Auto-Block Threshold", new BigDecimal("85.00"), true);
        FraudFlag flag = new FraudFlag(1, tx.getTransactionID(), 78.50, "High amount at financial merchant", LocalDateTime.now(), "Pending");

        System.out.println("\n--- Entities Created ---");
        System.out.println(customer);
        System.out.println(card);
        System.out.println(merchant);
        System.out.println(tx);
        System.out.println(rule);
        System.out.println(flag);

        // 2. Polymorphism demo: mixed PaymentInstrument list scored without instanceof
        List<PaymentInstrument> instruments = List.of(
                new CreditCard(101, "XXXX-XXXX-XXXX-1001", new BigDecimal("15000.00")),
                new DebitCard(102, "XXXX-XXXX-XXXX-1002", new BigDecimal("2500.00"))
        );

        double baseRiskScore = 60.0;
        System.out.println("\n--- Polymorphic Risk Scoring (Base Score = " + baseRiskScore + ") ---");
        for (PaymentInstrument instrument : instruments) {
            double weightedScore = instrument.calculateWeightedRisk(baseRiskScore);
            System.out.println(
                    instrument.getInstrumentType()
                    + " [" + instrument.getCardNumberMasked() + "]"
                    + " | Weight: " + instrument.getRiskWeight()
                    + " | Weighted Score: " + weightedScore
            );
        }

        // 3. Encapsulation & validation checks
        System.out.println("\n--- Validation Rule Checks ---");
        try {
            new Transaction(1002L, 101, 10, new BigDecimal("-50.00"), LocalDateTime.now(), "Pending");
        } catch (IllegalArgumentException ex) {
            System.out.println("Caught invalid Transaction amount: " + ex.getMessage());
        }

        try {
            new FraudFlag(2, 1001L, 120.0, "Score out of range", LocalDateTime.now(), "Pending");
        } catch (IllegalArgumentException ex) {
            System.out.println("Caught invalid FraudFlag score: " + ex.getMessage());
        }

        try {
            card.setStatus("UnknownStatus");
        } catch (IllegalArgumentException ex) {
            System.out.println("Caught invalid Card status: " + ex.getMessage());
        }

        System.out.println("\n=== Demo Completed Successfully ===");
    }
}
