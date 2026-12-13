# Jira and Agile Sprint Planning Guide for FraudShield

## 1. What Is Jira? (Web Platform Overview)

**Jira** (by Atlassian, accessed at `https://www.atlassian.com/software/jira`) is a web-based Agile project management and issue-tracking tool used by software teams to plan, track, and deliver work in short iterations called **Sprints**.

Instead of tracking tasks in spreadsheets or documents, Jira gives you:
- **Product Backlog:** A master list of everything that needs to be built in the project.
- **Sprints:** Fixed time-boxes (e.g., 2–3 days each in this 12-day case study, or 1–2 weeks in industry) where a committed set of tasks is completed.
- **Scrum Board:** A visual board with columns such as **To Do**, **In Progress**, and **Done** where you move task cards as you work.
- **Burndown / Velocity Tracking:** Charts showing how much work remains in the sprint.

---

## 2. Jira Issue Hierarchy

Jira organizes work from high-level goals down to daily work items:

| Jira Type | Meaning | How It Maps to FraudShield |
| :--- | :--- | :--- |
| **Epic** | A large milestone or module spanning one or more sprints | The 4 project phases (Database, OOP Domain, Real-Time Pipeline, DB Connectivity & Testing) |
| **Story** | A functional goal written from a user/system perspective | E.g. *"As a fraud analyst, I want high-risk transactions flagged automatically"* |
| **Task** | Concrete technical work to complete a story or sprint item | Exact Task IDs from the case study: `S1-T1` through `S4-T11` |
| **Sub-task** | Smaller checklist steps inside a Task | E.g. *"Write `Transaction` table DDL"*, *"Add `idx_transaction_card_occurred` index"* |

---

## 3. How to Set Up FraudShield in Jira (Step-by-Step)

1. Go to Atlassian Jira (`https://www.atlassian.com/software/jira`) and sign in (free plan supports up to 10 users).
2. Click **Create project** -> choose **Scrum** template -> select **Team-managed** (simplest for solo/student projects).
3. Name the project **FraudShield** (Key: `FS`).
4. Open the **Backlog** tab and create **4 Epics** (one per Sprint):
   - `Epic 1: Sprint 1 - FraudShieldDB Design`
   - `Epic 2: Sprint 2 - OOP Domain Model`
   - `Epic 3: Sprint 3 - Services, Exceptions & Real-Time Pipeline`
   - `Epic 4: Sprint 4 - JDBC, Dashboard & Testing`
5. Create **Tasks** in the Backlog using the exact IDs (`S1-T1` .. `S4-T11`) and time estimates from Section 6 of the case study, and link each task to its Epic.
6. Click **Create Sprint** for **Sprint 1 (Days 1–2)**, drag `S1-T1` through `S1-T6` into **Sprint 1**, and click **Start Sprint**.
7. Move cards across **To Do -> In Progress -> Done** on the **Board** tab as you finish each task.

---

## 4. Complete Jira Backlog Mapping (All 4 Sprints)

### Epic 1 — Sprint 1: Database (Days 1–2)
| Case Study ID | Jira Issue Summary | Type | Estimate |
| :--- | :--- | :--- | :--- |
| `S1-T1` | Set up Git repository and layered Java project (`entity`, `dao`, `exception`, `util`, `main`, `tests`) | Task | 2 hrs |
| `S1-T2` | Design ER diagram for 6 entities and 4 relationships | Task | 3 hrs |
| `S1-T3` | Write DDL scripts (`CREATE TABLE`) for `FraudShieldDB` with PKs, FKs, constraints, and index | Task | 4 hrs |
| `S1-T4` | Insert sample data (10+ rows per table, 200+ rows in `Transaction`) | Task | 2 hrs |
| `S1-T5` | Verify schema constraints (valid and invalid rows for UNIQUE, CHECK, DEFAULT, FK) | Task | 3 hrs |
| `S1-T6` | Sprint 1 review, demo schema/data, commit and tag `sprint-1` | Task | 1 hr |

### Epic 2 — Sprint 2: Object-Oriented Programming (Days 3–5)
| Case Study ID | Jira Issue Summary | Type | Estimate |
| :--- | :--- | :--- | :--- |
| `S2-T1` | Create entity classes (`Customer`, `Card`, `Merchant`, `Transaction`, `FraudFlag`, `RiskRule`) | Task | 4 hrs |
| `S2-T2` | Build `PaymentInstrument` abstract class + `CreditCard` and `DebitCard` subtypes (polymorphism) | Task | 5 hrs |
| `S2-T3` | Apply encapsulation and setter/constructor validation without DB code | Task | 3 hrs |
| `S2-T4` | Write console demo of domain model and polymorphism | Task | 3 hrs |
| `S2-T5` | Sprint 2 review, commit and tag `sprint-2` | Task | 1 hr |

### Epic 3 — Sprint 3: Advanced Programming (Days 6–8)
| Case Study ID | Jira Issue Summary | Type | Estimate |
| :--- | :--- | :--- | :--- |
| `S3-T1` | Define `IFraudShieldService` interface with all 8 methods | Task | 3 hrs |
| `S3-T2` | Create `CardNotFoundException` and `CardBlockedException` | Task | 2 hrs |
| `S3-T3` | Implement 4 in-memory analytics methods on collections | Task | 4 hrs |
| `S3-T4` | Build simulated transaction stream (virtual threads + bounded queue + worker pool) | Task | 5 hrs |
| `S3-T5` | Build scheduled review-timeout sweep, concurrent merchant aggregation, and alert fan-out | Task | 5 hrs |
| `S3-T6` | Implement in-memory service rules for pipeline execution | Task | 5 hrs |
| `S3-T7` | Code review and refactor | Task | 2 hrs |
| `S3-T8` | Sprint 3 review, commit and tag `sprint-3` | Task | 1 hr |

### Epic 4 — Sprint 4: Database Connectivity, Unit Testing & Integration (Days 9–12)
| Case Study ID | Jira Issue Summary | Type | Estimate |
| :--- | :--- | :--- | :--- |
| `S4-T1` | Create `db.properties` and `PropertyUtil.getPropertyString()` | Task | 2 hrs |
| `S4-T2` | Create `DBConnection.getConnection()` | Task | 2 hrs |
| `S4-T3` | Implement `FraudShieldServiceImpl` group 1 (`registerCard`, `blockCard`, `unblockCard`, `recordTransaction`) | Task | 6 hrs |
| `S4-T4` | Implement `FraudShieldServiceImpl` group 2 (`evaluateRisk`, `flagTransaction`, `reviewFlag`, `getMerchantRiskSnapshot`) | Task | 6 hrs |
| `S4-T5` | Build live console dashboard and menu in `MainModule` (`FraudShieldApp`) | Task | 4 hrs |
| `S4-T6` | Add input validation and exception handling in `MainModule` | Task | 2 hrs |
| `S4-T7` | Write JUnit 5 + Mockito unit tests (`TC01`–`TC09` + 25+ total tests) | Task | 4 hrs |
| `S4-T8` | Measure and assert end-to-end latency (`TC10`: 500 tx/sec for 30s < 2s) | Task | 3 hrs |
| `S4-T9` | End-to-end integration testing and bug fixing | Task | 4 hrs |
| `S4-T10` | Write `README.md` with setup, SQL scripts, run steps, and sample output | Task | 2 hrs |
| `S4-T11` | Final push to GitHub, tag, and 10-minute demo | Task | 2 hrs |

---

## 5. Agile Ceremonies to Follow

1. **Sprint Planning (Start of Sprint):** Move that Sprint's tasks from Backlog into the active Sprint and verify estimates.
2. **Daily Stand-up (15 mins/day):** Answer 3 questions: *What did I finish yesterday? What will I do today? Any blockers?*
3. **Sprint Review (End of Sprint):** Demo the sprint's working deliverable to the trainer (`Sprint 1`: ER diagram + SQL schema + sample data + constraint verification) and tag the commit (`sprint-1`).
4. **Retrospective (10 mins after Review):** Note 1 thing that went well and 1 thing to improve for the next sprint.
