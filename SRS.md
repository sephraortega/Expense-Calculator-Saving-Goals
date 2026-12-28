SOFTWARE REQUIREMENTS
SPECIFICATION
Personal Expense and Planning Application
Version 1.1  |  Draft for implementation  |  27 December 2026

Document control	Value
Document status	Draft baseline / minimum viable product specification
Intended audience	Owner/developer, testers, maintainers
Primary implementation	Java 17+ with SQLite
Deployment model	Local, single-user installation; multiple independent planning ledgers
Source basis	User-provided Personal Expense and planning draft, with requested savings-goal extension
Supersedes	Version 1.0 concept SRS
Revision History
Version	Date	Changes
1.0	27 Dec 2026	Initial formalization of supplied concept draft.
1.1	27 Dec 2026	Added savings goals and funding modes; Java-only scope; corrected tax arithmetic; specified password hashing; narrowed monthly budgeting to MVP rules.
1. Introduction
1.1 Purpose
This Software Requirements Specification (SRS) defines the functional and non-functional requirements for a locally operated personal expense, income-allocation, budgeting, and savings-planning application. It is intended to guide implementation, verification, and future enhancement.
1.2 Scope
The application allows one local user to maintain multiple independent planning ledgers. It records deposits and expenses, allocates deposits across percentage-based categories, tracks balances and history, and supports savings goals with either deadline-based contribution calculations or income-based time estimates. The initial interface may be command-line based; a polished graphical interface is not required.
1.3 Intended Use and Limitations
The application is for personal use, study, and development. It is not a bank, payroll processor, tax-preparation system, investment product, or professional financial-advice service. Tax calculations and income projections are estimates based only on user-entered assumptions.
1.4 Definitions
Term	Definition
User	The owner of the local application account.
Ledger	An independent planning account belonging to the local user.
Category	A budget allocation bucket within a ledger.
Deposit	A positive income amount entered by the user.
Allocation plan	A set of category percentages totaling exactly 100%.
Locked savings goal	A savings balance excluded from ordinary spendable category balances.
Pre-allocation funding	A goal contribution withheld from a gross deposit before the remaining deposit is split among percentage categories.
Locked-category funding	A goal contribution transferred from an existing category into the separate locked goal balance.
Basis point	One hundredth of one percentage point; 10,000 basis points equals 100%.
2. Overall Description
2.1 Product Perspective
The product is a standalone Java application backed by a local SQLite database. Normal operation must not require a remote service. The database stores account credentials, ledgers, categories, transactions, savings goals, goal contributions, settings, and audit history.
2.2 User Profile
The intended user is a single owner/operator who enters personal financial information and manages all ledgers on the same local installation.
2.3 Operating Environment
•	Java 17 or later and Maven.
•	SQLite database accessed through a JDBC-compatible SQLite driver.
•	Desktop operating system with a supported Java runtime.
•	Local filesystem access for database persistence and backups.
2.4 Design and Implementation Constraints
•	Persist monetary values as integer cents. Do not use binary floating-point values for stored money or exact financial calculations.
•	Use database transactions for multi-step financial updates.
•	Validate inputs in application/business logic before committing changes.
•	Category balances are isolated; ordinary expenses cannot borrow from another category.
•	All user ledgers remain isolated except through an explicit future transfer feature.
2.5 MVP Priorities
The MVP focuses on secure local access, ledger/category allocation, deposits, category-limited expenses, savings-goal calculations and locked contributions, and persistent history. Monthly budgeting is intentionally concise: category balances carry forward; deposits are allocated using the active plan; spending cannot exceed the available category balance. Advanced prior-month allowance caps and calendar reconciliation are deferred.
3. Functional Requirements
3.1 Local Account and Authentication
FR-001 — The system shall allow the user to register one local user profile with a unique username.
FR-002 — The system shall authenticate the user before allowing access to personal ledgers.
FR-003 — Passwords shall contain 8–30 characters, at least one numeric digit, and at least one special character.
FR-004 — The system shall store passwords only as salted, computationally expensive password hashes using PBKDF2-HMAC-SHA256 or an equivalently strong password-hashing algorithm. Plaintext passwords and unsalted fast hashes shall not be stored.
FR-005 — The system shall compare password hashes using a constant-time comparison where supported.
FR-006 — The system shall preserve account and application data across application restarts.
3.2 Planning Ledgers and Allocation Plans
FR-007 — The user shall be able to create and select multiple independent ledgers under the authenticated local profile.
FR-008 — Each new ledger shall begin with a selected preset plan or a valid custom plan.
FR-009 — The system shall provide preset 50/30/20, 60/30/10, and 80/10/10 allocation plans using the draft's Needs, Wants, and Savings classifications.
FR-010 — The user shall be able to create custom categories and assign each a whole-number percentage that is a multiple of 5; all percentages shall total exactly 100%.
FR-011 — The user shall be able to change the active allocation plan. A plan change shall not silently erase existing balances; the implementation shall preserve category balances and require an explicit mapping for renamed or removed categories.
FR-012 — The system shall not allow one ledger's transactions or balances to affect another ledger.
3.3 Deposits, Expenses, and Balances
FR-013 — The user shall be able to record a positive deposit amount, date, and optional description.
FR-014 — The system shall allocate a deposit among categories using the active percentages, with rounding remainder assigned deterministically so allocated cents equal the deposit amount.
FR-015 — The user shall be able to record an expense with a positive amount, date, category, and description.
FR-016 — An expense shall reduce only the selected category balance.
FR-017 — The system shall reject an expense that exceeds the selected category's available balance; it shall not borrow from other categories.
FR-018 — The system shall display category balances and the combined spendable ledger balance.
FR-019 — Unused category balances shall carry forward in their original categories. They shall not be redistributed automatically.
FR-020 — The system shall maintain transaction and audit history for deposits, expenses, allocations, and configuration changes.
3.4 Savings Goals
The savings-goal feature provides a target amount, a planning method, a funding method, and a creation-time editability setting. Goal balances are tracked separately from ordinary category balances and are not available for normal expense transactions.
FR-021 — The user shall be able to create a savings goal with a nonblank name and a positive target amount.
FR-022 — The user shall select one of two planning methods: (a) a target date, or (b) an income-based estimate.
FR-023 — For a target-date goal, the user shall enter a future target date. The system shall calculate the contribution required per day, week, month, and year to reach the remaining target by that date.
FR-024 — The deadline calculations shall use the remaining goal amount (target less amount already saved). Daily and weekly amounts shall be based on calendar days; monthly and yearly projections may use clearly disclosed 30-day and 365-day planning approximations.
FR-025 — For an income-based goal, the user shall enter a positive income amount and select hourly, daily, weekly, monthly, or yearly frequency.
FR-026 — If hourly income is selected, the user shall also enter expected hours worked per week. The application shall use that schedule to estimate annual income.
FR-027 — For an income-based goal, the system shall estimate the time required to reach the remaining target assuming the entered income remains constant. The result shall clearly state the savings assumption used; the default theoretical projection assumes 100% of entered gross income is saved.
FR-028 — The system shall allow the user to select one of two goal funding modes at goal creation.
FR-029 — In Pre-allocation mode, the user shall specify a goal contribution from a gross deposit. The contribution shall be withheld first; only the remaining deposit shall be distributed using the ledger's active percentage plan.
FR-030 — In Locked-category mode, the user shall transfer a contribution from an existing category balance into the goal's separate locked balance. The source category shall be reduced by the same amount.
FR-031 — The system shall reject contributions that are negative, exceed the gross deposit, exceed the remaining goal target, or exceed the source category balance.
FR-032 — The system shall not include locked goal funds in spendable category balances or permit ordinary expenses to withdraw those funds.
FR-033 — The system shall display each goal's target, saved amount, remaining amount, planning method, funding mode, and status.
FR-034 — At goal creation, the user shall explicitly choose whether the goal may be edited later.
FR-035 — If editability is enabled, the user may change the goal name, target, and (for deadline goals) target date. A revised target may not be lower than the amount already saved.
FR-036 — If editability is disabled, the system shall reject goal edits through the normal application interface.
FR-037 — The system shall mark a goal complete when its saved balance reaches its target and shall preserve its contribution history.
FR-038 — Goal creation, edits, and contributions shall be recorded in transaction/audit history.
3.5 Search, Reporting, and History
FR-039 — The system shall display chronological transaction and audit history.
FR-040 — The user shall be able to view monthly deposit and expense totals and category expense totals in a future reporting increment.
FR-041 — The planned search interface shall filter expenses by date range, category, and amount.
3.6 Hourly Pay and Optional Tax Estimates
FR-042 — The system shall provide a non-persistent hourly-pay calculator using hourly rate, hours, and minutes.
FR-043 — The hourly-pay calculator shall not alter ledger balances or create financial transactions.
FR-044 — The user may enable or disable optional tax estimates and enter/edit income-tax and sales-tax percentages.
FR-045 — When income-tax estimation is enabled, the configured user-entered percentage shall be applied to the applicable gross deposit before category allocation; the application shall identify the result as an estimate.
FR-046 — When sales-tax estimation is enabled, the configured percentage shall be applied to the taxable expense base and added to the category deduction. The tax rate shall be user-configured.
FR-047 — The application shall not claim to calculate authoritative federal or state withholding. It shall not infer tax rates from location or personal status.
4. Business Rules
•	BR-001: Monetary values are stored as integer cents; display formatting may show two decimal places.
•	BR-002: Deposits and contributions are positive input amounts. Transaction type determines whether a balance is increased or decreased.
•	BR-003: A valid allocation plan totals exactly 100%; custom percentages are multiples of 5.
•	BR-004: A category cannot have a negative balance as a result of an ordinary expense.
•	BR-005: Categories cannot borrow from one another. A future transfer must be an explicit paired transaction.
•	BR-006: Unused category balances carry forward in their original categories.
•	BR-007: Where income-tax estimates are enabled, a gross deposit is reduced by the configured income-tax estimate first; a pre-allocation savings contribution is then withheld from the after-tax remainder; the remaining deposit is allocated by the active percentage plan.
•	BR-008: Locked-category savings contributions reduce the source category and increase the separate goal balance by the same number of cents.
•	BR-009: Locked savings balances are excluded from normal spendable balances until the goal is completed; any release/use workflow after completion must be explicit and audited.
•	BR-010: Goal editability is selected at creation. A goal marked non-editable cannot be changed through normal application functions.
•	BR-011: All balance changes and their corresponding transaction/history records must commit atomically or roll back together.
•	BR-012: Income-based goal forecasts are estimates based on constant user-entered income. They are not guarantees.
5. Minimum Viable Product Monthly Budget Model
For the MVP, monthly budgeting is intentionally limited to the following concise rules:
1.	Category balances persist across month boundaries; unused amounts carry forward in their original categories.
2.	Every deposit is allocated according to the currently active percentage plan, except any pre-allocation savings contribution and any configured income-tax estimate deducted first.
3.	Expenses are allowed only when the selected category has sufficient available balance.
4.	The MVP does not enforce a separate previous-month-income spending cap, reset category balances, or redistribute carryover. Those rules require a separately versioned monthly-budget specification and are deferred.
6. External Interface Requirements
6.1 User Interface
A text-based command-line interface is acceptable for the MVP. It shall provide clear prompts, input validation, ledger selection, category balance views, savings-goal creation and contribution workflows, and actionable error messages.
6.2 Software Interfaces
•	Java 17+ runtime.
•	SQLite database through JDBC driver.
•	Maven for dependency and build management.
6.3 Data Persistence
SQLite shall persist user records, password hashes, ledgers, allocation categories, transactions, savings goals, goal contribution events, tax settings, and audit history. Foreign keys and transactions shall be used to protect referential and financial consistency.
7. Non-Functional Requirements
NFR-001 — The system shall preserve committed data across normal shutdown and restart.
NFR-002 — The system shall use PBKDF2-HMAC-SHA256 with a unique random salt and an appropriately high work factor (minimum 210,000 iterations for this draft baseline), or a stronger equivalent, for password storage.
NFR-003 — Passwords shall never be stored or logged in plaintext.
NFR-004 — The system shall use parameterized SQL statements for user-supplied database values.
NFR-005 — Multi-step balance updates shall be atomic and use rollback on failure.
NFR-006 — The system shall validate user input before changing persistent data.
NFR-007 — The codebase shall be modular, readable, and accompanied by repeatable unit/smoke and database integration tests.
NFR-008 — The application shall operate locally and shall not transmit financial or credential data to remote services.
NFR-009 — The application shall provide understandable errors for invalid dates, amounts, percentages, insufficient funds, invalid goal configurations, and authentication failures.
NFR-010 — Database backups shall be possible using ordinary SQLite backup/copy procedures while the application is closed.
8. Data Requirements
Entity	Minimum stored data
User	ID, unique username, password hash, salt/algorithm/work-factor encoding.
Ledger	ID, owner ID, name, active plan, optional tax settings.
Category	ID, ledger ID, name, allocation percentage, spendable balance in cents.
Transaction	ID, ledger ID, optional category ID, kind, amount in cents, date, description/status.
Savings goal	ID, ledger ID, name, target/saved cents, strategy, funding mode, deadline or income inputs, editability, status.
Goal event	ID, goal ID, ledger ID, event date, contribution cents, event description.
History	ID, ledger ID, timestamp, event detail.
9. Validation and Acceptance Criteria
5.	Registration rejects passwords shorter than 8 or longer than 30 characters, or missing a digit or special character; accepted passwords are stored as salted PBKDF2 hashes.
6.	A deposit under a preset plan increases category balances by amounts whose sum equals the deposit to the cent.
7.	A custom allocation whose percentages are not multiples of 5 or do not total exactly 100% is rejected.
8.	An expense from a sufficiently funded category reduces only that category; an expense exceeding its balance is rejected without partial balance changes.
9.	Two ledgers belonging to the same user remain independent.
10.	A deadline goal displays daily, weekly, monthly, and yearly contribution amounts that cover the remaining target by the chosen deadline within the documented period approximations.
11.	An hourly income-based goal requires hours per week; daily, weekly, monthly, and yearly income inputs do not require hours.
12.	A pre-allocation goal contribution is withheld before percentage allocation; the allocated category increments sum to gross deposit minus contribution.
13.	A locked-category contribution reduces the chosen category and increases the goal's locked saved amount by exactly the same cents.
14.	A goal created as non-editable rejects an edit; an editable goal accepts valid edits but does not allow a target below the amount already saved.
15.	Goal funds cannot be spent through ordinary category-expense operations.
16.	After application restart, goals, goal balances, ledger balances, and contribution history remain available.
10. Tax Calculation Clarification
The earlier concept example states that a $150 expense plus 0.8% sales tax totals $162. This is arithmetically incorrect. 0.8% of $150 is $1.20, so the correct total is $151.20. A total of $162 would correspond to an 8% tax rate. The application shall calculate tax as: tax = round(base amount × configured rate, to cents); total deduction = base amount + tax. Tax rates are user-entered estimates, not built-in legal rates.
Income tax treatment in this MVP is a user-configured flat percentage estimate. Actual payroll withholding depends on multiple factors and may differ materially. The application shall not describe its estimate as official withholding or tax advice.
11. Security and Privacy
•	Use a unique username; enforce uniqueness in the database.
•	Do not require globally unique passwords. Password uniqueness is not a sound security control and would require unsafe password comparison/storage practices. Independent users may choose the same password; each password is hashed with a unique salt.
•	Use salted PBKDF2-HMAC-SHA256 (or stronger) with a high iteration count, and constant-time hash comparison.
•	Do not log credentials, password values, or sensitive authentication inputs.
•	Use prepared statements, SQLite foreign-key enforcement, and transactional updates.
•	Protect the local database using operating-system account permissions and device encryption where available.
12. Assumptions, Dependencies, and Deferred Decisions
•	The user enters gross or net income consistently; the MVP does not automatically connect to banks or payroll systems.
•	Income-based savings forecasts assume the stated income remains constant. The initial theoretical forecast assumes all stated gross income is available for saving; a future iteration should add a savings percentage and optionally model taxes/expenses.
•	Hourly income projections use expected hours worked per week and a 52-week annualization assumption.
•	Deadline monthly/yearly amounts use 30-day and 365-day approximations. A later release may use calendar-month boundaries.
•	After a goal is completed, the policy for releasing, spending, or transferring the locked balance should be confirmed. The MVP keeps it separately tracked and does not silently unlock it.
•	Advanced monthly spending caps based on prior-month deposits, category allowance resets, and carryover reconciliation are deferred.
•	Expense edit/delete, inter-ledger transfers, comprehensive reporting/search, and full tax-engine behavior are future increments unless explicitly implemented and verified.
13. Traceability and Implementation Baseline
Capability	MVP target status
Local login with salted password hashing	Required
Multiple ledgers and preset/custom allocation	Required
Deposits and category-limited expenses	Required
Category carryover and transaction history	Required
Deadline-based savings goal projections	Required
Income-based savings goal projections	Required
Pre-allocation and locked-category goal funding	Required
Goal editability chosen at creation	Required
Concise monthly budgeting	Required
Advanced monthly caps, transfer workflow, full reports/search	Deferred
Configurable tax estimate	Specified; implementation increment may follow
Expense edit/delete	Deferred unless separately completed and tested
Appendix A. Core Savings Calculations
Deadline method: remaining goal = target − amount already saved. Required contribution per period = remaining goal ÷ number of periods, rounded upward to the next cent so the target is not underfunded by rounding. For monthly and yearly display, the MVP approximates periods using 30 and 365 days.
Income method: annualized income is estimated from the selected frequency (hourly rate × expected weekly hours × 52; daily amount × 260 workdays; weekly amount × 52; monthly amount × 12; yearly amount × 1). Estimated time = remaining goal ÷ annualized income. This baseline assumes 100% of gross income is saved and must be labelled a theoretical estimate.
Appendix B. Source Basis
This specification is based on the six-page user-provided “Personal Expense and planning” draft and the user's subsequent written clarification requesting savings goals, correction of the tax arithmetic, stronger password security, a concise MVP monthly-budget model, and a Java-only implementation. Where the original draft was ambiguous, the assumptions and deferred decisions are stated explicitly rather than silently treated as settled requirements.
