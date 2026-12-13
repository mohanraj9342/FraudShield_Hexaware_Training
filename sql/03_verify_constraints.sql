-- ============================================================
-- FraudShieldDB Constraint Verification Script (MySQL 8+)
-- Sprint 1 - Task S1-T5
-- ============================================================

USE FraudShieldDB;

-- ------------------------------------------------------------
-- 1. Row count check across all 6 tables
-- ------------------------------------------------------------
SELECT 'Customer' AS TableName, COUNT(*) AS RowCount FROM Customer
UNION ALL
SELECT 'Card', COUNT(*) FROM Card
UNION ALL
SELECT 'Merchant', COUNT(*) FROM Merchant
UNION ALL
SELECT 'Transaction', COUNT(*) FROM `Transaction`
UNION ALL
SELECT 'FraudFlag', COUNT(*) FROM FraudFlag
UNION ALL
SELECT 'RiskRule', COUNT(*) FROM RiskRule;

-- ------------------------------------------------------------
-- 2. UNIQUE Constraint Test (Customer.Email)
-- ------------------------------------------------------------
-- Valid insert (unique email): EXPECTED TO SUCCEED
INSERT INTO Customer (CustomerID, FirstName, LastName, Email)
VALUES (9001, 'Test', 'ValidUser', 'test.valid.user@example.com');

-- Invalid insert (duplicate email): EXPECTED TO FAIL (Duplicate entry)
-- INSERT INTO Customer (CustomerID, FirstName, LastName, Email)
-- VALUES (9002, 'Test', 'DupUser', 'test.valid.user@example.com');

-- ------------------------------------------------------------
-- 3. DEFAULT Constraint Test (Card.Status, Transaction.Status, FraudFlag.ReviewStatus, RiskRule.Active)
-- ------------------------------------------------------------
-- Valid insert omitting Status -> defaults to 'Active': EXPECTED TO SUCCEED
INSERT INTO Card (CardID, CustomerID, CardNumberMasked)
VALUES (9001, 9001, 'XXXX-XXXX-XXXX-9001');

SELECT CardID, Status FROM Card WHERE CardID = 9001;

-- ------------------------------------------------------------
-- 4. CHECK Constraint Test (Transaction.Amount > 0, FraudFlag.RiskScore 0..100)
-- ------------------------------------------------------------
-- Valid insert (Amount > 0): EXPECTED TO SUCCEED
INSERT INTO `Transaction` (TransactionID, CardID, MerchantID, Amount, OccurredAt)
VALUES (90001, 9001, 1, 250.00, '2026-12-13 10:00:00.000000');

SELECT TransactionID, Status FROM `Transaction` WHERE TransactionID = 90001;

-- Invalid insert (negative Amount): EXPECTED TO FAIL (chk_transaction_amount violated)
-- INSERT INTO `Transaction` (TransactionID, CardID, MerchantID, Amount, OccurredAt)
-- VALUES (90002, 9001, 1, -50.00, '2026-12-13 10:01:00.000000');

-- Invalid insert (RiskScore > 100): EXPECTED TO FAIL (chk_fraudflag_score violated)
-- INSERT INTO FraudFlag (FlagID, TransactionID, RiskScore, Reason, FlaggedAt)
-- VALUES (9001, 90001, 150.00, 'Invalid score test', '2026-12-13 10:00:01.000000');

-- ------------------------------------------------------------
-- 5. FOREIGN KEY Constraint Test (Card.CustomerID, Transaction.CardID)
-- ------------------------------------------------------------
-- Invalid insert (non-existent CustomerID = 99999): EXPECTED TO FAIL (fk_card_customer violated)
-- INSERT INTO Card (CardID, CustomerID, CardNumberMasked)
-- VALUES (9002, 99999, 'XXXX-XXXX-XXXX-9002');

-- Invalid insert (non-existent MerchantID = 99999): EXPECTED TO FAIL (fk_transaction_merchant violated)
-- INSERT INTO `Transaction` (TransactionID, CardID, MerchantID, Amount, OccurredAt)
-- VALUES (90003, 9001, 99999, 100.00, '2026-12-13 10:02:00.000000');

-- ------------------------------------------------------------
-- 6. Cleanup verification rows
-- ------------------------------------------------------------
DELETE FROM `Transaction` WHERE TransactionID = 90001;
DELETE FROM Card WHERE CardID = 9001;
DELETE FROM Customer WHERE CustomerID = 9001;
