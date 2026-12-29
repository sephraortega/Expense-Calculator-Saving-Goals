# Expense-Calculator-Saving-Goals
piggy-backing off badge project, with personal twist and saving goals
/**unedit README*/
# Personal Expense Planner (Java)

Local command-line MVP for personal use, study, and development.

## Requirements
- Java 17+
- Maven 3.8+
- Internet access once to download the SQLite JDBC dependency (the application itself stores data locally).

## Run
```bash
mvn clean package
mvn exec:java -Dexec.mainClass=personal.Main
```
The local SQLite database is `expense-planner.db` in the working directory. Back it up before experimenting.

## Test
```bash
mvn test-compile exec:java -Dexec.mainClass=personal.PlannerTests
```

## Savings goals
Create a goal using either:
1. **Deadline-based:** enter a target amount and target date. The application calculates the required daily, weekly, monthly, and yearly contributions. Month/year figures use 30/365-day approximations.
2. **Income-based:** enter a consistent hourly, daily, weekly, monthly, or yearly income. Hourly projections require expected hours worked per week. The estimate assumes 100% of stated gross income is saved and is therefore a theoretical maximum; it is not a spending-aware forecast.

Choose one funding mode at creation:
- `PRE_ALLOCATION`: each contribution is withheld from a gross deposit before the remainder is distributed among percentage-plan categories. Use menu option 11 and provide both the gross deposit and contribution.
- `LOCKED_CATEGORY`: move money from an existing category into the goal's separate locked balance. Those funds are not spendable through normal category expenses. After the target is reached, menu option 14 releases the completed balance into a category selected by the user.

The goal's editability is selected at creation. If enabled, its name, target, and (for deadline goals) deadline can be changed; the target cannot be reduced below the amount already saved. If disabled, the goal is immutable through the current interface.

## Tax estimates\nEnable or disable configured tax estimates with menu option 15. Income-tax estimate is deducted from gross deposits before any pre-allocation goal contribution and percentage allocation. Sales-tax estimate is added to the entered expense base and deducted from that category. Rates are entered as basis points (100 basis points = 1%). Example: 0.8% = 80 basis points; on $150.00 the tax is $1.20 and the total is $151.20. The calculator (menu option 13) also demonstrates that 8% on $150.00 totals $162.00. These are user-configured estimates, not authoritative tax calculations.\n\n## Implemented MVP scope
- Local SQLite persistence, local registration/login, multiple independent ledgers.
- PBKDF2-HMAC-SHA256 salted password hashing (210,000 iterations).
- Password length 8-30 characters, at least one digit and one special character.
- Preset/custom allocation plans, deposits, category-limited expenses, dashboard, history, hourly pay calculator.
- Savings goal creation, projections, locked contributions, optional goal editing, and release of completed goal funds into a selected category.

## Known limitations / next development steps
- This is a serious educational prototype, not a security-audited financial product. Use full-disk encryption and operating-system account protection for sensitive local data.
- Monthly budget/carryover enforcement remains deliberately minimal and needs a separately specified calendar-period model.
- Expense edit/delete, inter-ledger transfers, full reporting/search, and complete tax processing are not yet implemented.
- Income-based savings forecasts assume gross income remains constant and 100% is saved. Add an explicit savings percentage and net-of-tax setting before treating these projections as practical.
- Passwords are not required to be globally unique. Unique usernames are enforced; allowing independent users to choose the same password is normal security practice and avoids storing/comparing recoverable password values.
- Category-plan changes and custom-category migration need balance-preserving safeguards before production use.
