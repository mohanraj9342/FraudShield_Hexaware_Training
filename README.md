# FraudShield — Real-Time Payment Fraud Detection Engine

Console-based Java 21 application for Meridian Pay that scores card-not-present payment transactions in real time, applies rolling velocity rules, auto-blocks high-risk cards, flags gray-zone transactions for analyst review, and tracks live per-merchant risk snapshots.

---

## Project Structure

```text
FraudShield/
├── pom.xml
├── db.properties.example
├── docs/
│   ├── 01_Jira_Agile_Sprint_Planning.md
│   ├── 02_Sprint_1_Plan.md
│   ├── 03_ER_Diagram.md
│   ├── FraudShield_ER_Diagram.png
│   └── FraudShield_Sprint_Plan.xlsx
├── sql/
│   ├── 01_schema_mysql.sql
│   ├── 02_sample_data.sql
│   └── 03_verify_constraints.sql
└── src/
    ├── main/java/com/fraudshield/
    │   ├── entity/       # Customer, Card, Merchant, Transaction, FraudFlag, RiskRule, PaymentInstrument, CreditCard, DebitCard
    │   ├── dao/          # IFraudShieldService, InMemoryFraudShieldService, FraudShieldServiceImpl, FraudAnalyticsService
    │   ├── exception/    # CardNotFoundException, CardBlockedException
    │   ├── util/         # PropertyUtil, DBConnection
    │   └── main/         # MainModule (console app), DomainModelDemo, Sprint3PipelineDemo, TransactionPipeline
    └── test/java/com/fraudshield/
        ├── FraudShieldDomainAndRulesTest.java
        ├── FraudAnalyticsAndServiceMockTest.java
        └── PipelineLatencyBenchmarkTest.java
```

---

## Database Setup (MySQL 8.4 / MariaDB)

1. Run the SQL scripts in order:
   ```bash
   mysql -u root -p < sql/01_schema_mysql.sql
   mysql -u root -p < sql/02_sample_data.sql
   mysql -u root -p < sql/03_verify_constraints.sql
   ```
2. Create a local `db.properties` file in the project root from the template:
   ```bash
   cp db.properties.example db.properties
   ```
   Update `password=` in `db.properties` with your database password (`db.properties` is gitignored).

---

## Running the Console Application

Using Maven (requires JDK 21+ and Maven):
```bash
mvn compile
mvn exec:java -Dexec.mainClass="com.fraudshield.main.MainModule"
```
To run without a database (in-memory stream mode):
```bash
mvn exec:java -Dexec.mainClass="com.fraudshield.main.MainModule" -Dexec.args="--in-memory"
```

---

## Running Unit Tests (`TC01`–`TC10`)

```bash
mvn test
```

---

## Sample Console Output

```text
============================================================
 FRAUDSHIELD LIVE CONSOLE DASHBOARD (JDBC/MySQL)
============================================================
Throughput: 145 txns scored | 48.33 tx/sec | Avg latency: 1.2 ms

--- Live Per-Merchant Risk Snapshot (Top 5) ---
  Merchant 1  (Merchant-1 ) | Tx: 18   | Flagged: 4   | Avg Score: 71.25
  Merchant 2  (Merchant-2 ) | Tx: 15   | Flagged: 2   | Avg Score: 65.00

--- 5 Most Recent Fraud Flags ---
  Flag #12  | Tx #142 | Score: 85.0  | Status: Pending   | Pending: 1s | Auto-block threshold exceeded

--- Menu ---
1. Refresh Dashboard
2. Approve / Reject Pending Fraud Flag
3. Register New Card
4. Block / Unblock Card
5. Record & Score Manual Transaction
6. View Merchant Risk Snapshot
7. Run OOP Domain Demo
0. Exit
```
