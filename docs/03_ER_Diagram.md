# FraudShieldDB — Entity-Relationship (ER) Diagram

## 1. ER Diagram (Mermaid)

```mermaid
erDiagram
    CUSTOMER ||--o{ CARD : "owns (1:N)"
    CARD ||--o{ TRANSACTION : "used_in (1:N)"
    MERCHANT ||--o{ TRANSACTION : "receives (1:N)"
    TRANSACTION ||--o{ FRAUD_FLAG : "triggers (1:N)"

    CUSTOMER {
        INT CustomerID PK "AUTO_INCREMENT"
        VARCHAR(50) FirstName "NOT NULL"
        VARCHAR(50) LastName "NOT NULL"
        VARCHAR(100) Email UK "UNIQUE, NOT NULL"
    }

    CARD {
        INT CardID PK "AUTO_INCREMENT"
        INT CustomerID FK "-> Customer(CustomerID)"
        VARCHAR(20) CardNumberMasked "NOT NULL"
        VARCHAR(20) Status "DEFAULT 'Active'"
    }

    MERCHANT {
        INT MerchantID PK "AUTO_INCREMENT"
        VARCHAR(100) MerchantName "NOT NULL"
        VARCHAR(50) Category "NOT NULL"
    }

    TRANSACTION {
        BIGINT TransactionID PK "AUTO_INCREMENT"
        INT CardID FK "-> Card(CardID)"
        INT MerchantID FK "-> Merchant(MerchantID)"
        DECIMAL(12_2) Amount "NOT NULL, > 0"
        DATETIME(6) OccurredAt "NOT NULL, INDEX(CardID, OccurredAt)"
        VARCHAR(20) Status "DEFAULT 'Pending'"
    }

    FRAUD_FLAG {
        INT FlagID PK "AUTO_INCREMENT"
        BIGINT TransactionID FK "-> Transaction(TransactionID)"
        DECIMAL(5_2) RiskScore "NOT NULL (0..100)"
        VARCHAR(200) Reason "NOT NULL"
        DATETIME(6) FlaggedAt "NOT NULL"
        VARCHAR(20) ReviewStatus "DEFAULT 'Pending'"
    }

    RISK_RULE {
        INT RuleID PK "AUTO_INCREMENT"
        VARCHAR(100) RuleName UK "UNIQUE, NOT NULL"
        DECIMAL(10_2) Threshold "NOT NULL, >= 0"
        BOOLEAN Active "DEFAULT TRUE"
    }
```

---

## 2. Relationships Summary

| Relationship | Cardinality | Foreign Key Mapping |
| :--- | :--- | :--- |
| **Customer – Card** | One-to-Many (`1:N`) | `Card.CustomerID` references `Customer.CustomerID` |
| **Card – Transaction** | One-to-Many (`1:N`) | `Transaction.CardID` references `Card.CardID` |
| **Merchant – Transaction** | One-to-Many (`1:N`) | `Transaction.MerchantID` references `Merchant.MerchantID` |
| **Transaction – FraudFlag** | One-to-Many (`1:N`) | `FraudFlag.TransactionID` references `Transaction.TransactionID` |
| **RiskRule** | Standalone config table | Stores active velocity/amount rules evaluated by the fraud engine |

---

## 3. Performance Index

- **`idx_transaction_card_occurred`** on `Transaction (CardID, OccurredAt)`: speeds up rolling velocity window queries (`COUNT`/`SELECT` by card within recent seconds/minutes).
