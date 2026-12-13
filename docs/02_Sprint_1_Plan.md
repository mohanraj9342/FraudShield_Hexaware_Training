# Week 1 / Sprint 1 Execution Plan — FraudShield

**Sprint Goal:** Set up the project repository and layered structure, design the ER diagram, create `FraudShieldDB` with all 6 tables and constraints, load sample data (200+ transactions), and verify every constraint.

**Target Duration:** Days 1–2 (15 estimated hours)  
**Target Tag:** `sprint-1`

---

## Day-by-Day Plan

### Day 1 (7 hrs)
| Task ID | Task | Deliverable | Est. | Status |
| :--- | :--- | :--- | :--- | :--- |
| `S1-T1` | Set up Git repo & Java 21 layered structure (`entity`, `dao`, `exception`, `util`, `main`, `tests`) | Folder layout + initialized Git repo on `main` | 2 hrs | Done |
| `S1-T2` | Design ER diagram with 6 entities and 4 relationships | `docs/03_ER_Diagram.md` | 3 hrs | Done |
| `S1-T3` (Part 1) | Write DDL for `Customer`, `Card`, `Merchant`, `Transaction`, `FraudFlag`, `RiskRule` | `sql/01_schema_mysql.sql` | 2 hrs | Done |

### Day 2 (8 hrs)
| Task ID | Task | Deliverable | Est. | Status |
| :--- | :--- | :--- | :--- | :--- |
| `S1-T3` (Part 2) | Finalize constraints (`PK`, `FK`, `UNIQUE`, `CHECK`, `DEFAULT`) and `(CardID, OccurredAt)` index | `sql/01_schema_mysql.sql` | 2 hrs | Done |
| `S1-T4` | Insert 10+ rows in every lookup/dimension table and 200+ rows in `Transaction` | `sql/02_sample_data.sql` | 2 hrs | Done |
| `S1-T5` | Test 1 valid and 1 invalid insert for each constraint type (`UNIQUE`, `CHECK`, `DEFAULT`, `FK`) | `sql/03_verify_constraints.sql` | 3 hrs | Done |
| `S1-T6` | Sprint 1 Review: demo schema & sample data to trainer, commit, and tag `sprint-1` | Local commit + `sprint-1` tag | 1 hr | Ready for Demo |

---

## Sprint 1 Task Board Snapshot

| To Do | In Progress | Done |
| :--- | :--- | :--- |
| `S1-T6` Demo to trainer & push to GitHub | — | `S1-T1` Repo & Java folder structure |
| | | `S1-T2` ER Diagram (`docs/03_ER_Diagram.md`) |
| | | `S1-T3` `FraudShieldDB` DDL (`sql/01_schema_mysql.sql`) |
| | | `S1-T4` Sample data (`sql/02_sample_data.sql`) |
| | | `S1-T5` Constraint checks (`sql/03_verify_constraints.sql`) |

---

## Sprint 1 Definition of Done (Checklist)
- [x] Separate repository folder created with Java layered directories (`entity`, `dao`, `exception`, `util`, `main`, `tests`)
- [x] ER diagram covers all 6 entities and 4 relationships
- [x] SQL script creates `FraudShieldDB` with all PKs, FKs, constraints, and `(CardID, OccurredAt)` index
- [x] Sample data inserts at least 10 rows per table and at least 200 rows in `Transaction`
- [x] Valid & invalid constraint test cases verified
- [ ] Remote GitHub repo linked (`git remote add origin <URL>`), pushed, and tagged `sprint-1` after trainer review
