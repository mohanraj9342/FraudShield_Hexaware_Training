-- ============================================================
-- FraudShieldDB Schema (MySQL 8+)
-- Sprint 1 - Task S1-T3
-- ============================================================

CREATE DATABASE IF NOT EXISTS FraudShieldDB;
USE FraudShieldDB;

-- Drop child tables first if re-running cleanly
DROP TABLE IF EXISTS FraudFlag;
DROP TABLE IF EXISTS `Transaction`;
DROP TABLE IF EXISTS Card;
DROP TABLE IF EXISTS RiskRule;
DROP TABLE IF EXISTS Merchant;
DROP TABLE IF EXISTS Customer;

-- 1. Customer
CREATE TABLE Customer (
    CustomerID INT AUTO_INCREMENT PRIMARY KEY,
    FirstName VARCHAR(50) NOT NULL,
    LastName VARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL,
    CONSTRAINT uq_customer_email UNIQUE (Email)
);

-- 2. Card
CREATE TABLE Card (
    CardID INT AUTO_INCREMENT PRIMARY KEY,
    CustomerID INT NOT NULL,
    CardNumberMasked VARCHAR(20) NOT NULL,
    Status VARCHAR(20) NOT NULL DEFAULT 'Active',
    CONSTRAINT fk_card_customer FOREIGN KEY (CustomerID) REFERENCES Customer(CustomerID),
    CONSTRAINT chk_card_status CHECK (Status IN ('Active', 'Blocked', 'Expired'))
);

-- 3. Merchant
CREATE TABLE Merchant (
    MerchantID INT AUTO_INCREMENT PRIMARY KEY,
    MerchantName VARCHAR(100) NOT NULL,
    Category VARCHAR(50) NOT NULL
);

-- 4. Transaction
CREATE TABLE `Transaction` (
    TransactionID BIGINT AUTO_INCREMENT PRIMARY KEY,
    CardID INT NOT NULL,
    MerchantID INT NOT NULL,
    Amount DECIMAL(12,2) NOT NULL,
    OccurredAt DATETIME(6) NOT NULL,
    Status VARCHAR(20) NOT NULL DEFAULT 'Pending',
    CONSTRAINT fk_transaction_card FOREIGN KEY (CardID) REFERENCES Card(CardID),
    CONSTRAINT fk_transaction_merchant FOREIGN KEY (MerchantID) REFERENCES Merchant(MerchantID),
    CONSTRAINT chk_transaction_amount CHECK (Amount > 0),
    CONSTRAINT chk_transaction_status CHECK (Status IN ('Pending', 'Approved', 'Flagged', 'Declined', 'Blocked'))
);

CREATE INDEX idx_transaction_card_occurred
    ON `Transaction` (CardID, OccurredAt);

-- 5. FraudFlag
CREATE TABLE FraudFlag (
    FlagID INT AUTO_INCREMENT PRIMARY KEY,
    TransactionID BIGINT NOT NULL,
    RiskScore DECIMAL(5,2) NOT NULL,
    Reason VARCHAR(200) NOT NULL,
    FlaggedAt DATETIME(6) NOT NULL,
    ReviewStatus VARCHAR(20) NOT NULL DEFAULT 'Pending',
    CONSTRAINT fk_fraudflag_transaction FOREIGN KEY (TransactionID) REFERENCES `Transaction`(TransactionID),
    CONSTRAINT chk_fraudflag_score CHECK (RiskScore >= 0 AND RiskScore <= 100),
    CONSTRAINT chk_fraudflag_review_status CHECK (ReviewStatus IN ('Pending', 'Approved', 'Rejected', 'Escalated'))
);

-- 6. RiskRule
CREATE TABLE RiskRule (
    RuleID INT AUTO_INCREMENT PRIMARY KEY,
    RuleName VARCHAR(100) NOT NULL,
    Threshold DECIMAL(10,2) NOT NULL,
    Active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_riskrule_name UNIQUE (RuleName),
    CONSTRAINT chk_riskrule_threshold CHECK (Threshold >= 0)
);
