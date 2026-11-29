NVP LEDGER: Database Entity Relationship Design (ERD)
Database name: NVPLedgerDB
Database type: Microsoft SQL Server
Schema status: Implemented (base schema, settings and notifications migration, and the category uniqueness constraint)
1. Database Overview

NVP LEDGER runs on a relational database with four core entities plus one for notifications:

Users
Categories
Transactions
Budgets
Notifications

Between them they store account info and preferences, financial categories, income and expense records, monthly budget allocations and persistent notifications

Primary keys, foreign keys, composite foreign keys, check constraints and unique constraints tie everything together and keep the data honest

Composite foreign keys stop a transaction or budget from pointing at a category that belongs to someone else. On top of that, the application separately restricts each user to their own data

2. Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : creates
    USERS ||--o{ TRANSACTIONS : records
    USERS ||--o{ BUDGETS : owns
    USERS ||--o{ NOTIFICATIONS : receives
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    CATEGORIES ||--o{ BUDGETS : receives

    USERS {
        BIGINT UserID PK
        VARCHAR FullName "100; NOT NULL"
        VARCHAR Email "150; NOT NULL, UNIQUE"
        VARCHAR PasswordHash "255; NOT NULL"
        VARCHAR Role "20; NOT NULL, CHECK USER or ADMIN"
        DATETIME2 CreatedAt "NOT NULL"
        BIT BudgetAlertsEnabled "NOT NULL"
        BIT TransactionAlertsEnabled "NOT NULL"
        VARCHAR DateFormat "20; NOT NULL"
    }

    CATEGORIES {
        BIGINT CategoryID PK
        BIGINT UserID FK "NOT NULL"
        VARCHAR CategoryName "100; NOT NULL"
        VARCHAR CategoryType "20; NOT NULL, CHECK INCOME or EXPENSE"
    }

    TRANSACTIONS {
        BIGINT TransactionID PK
        BIGINT UserID FK "NOT NULL"
        BIGINT CategoryID FK "NOT NULL"
        DECIMAL Amount "12,2; NOT NULL, CHECK greater than zero"
        DATE TransactionDate "NOT NULL"
        VARCHAR Type "20; NOT NULL, CHECK INCOME or EXPENSE"
        VARCHAR Note "255; NULL"
    }

    BUDGETS {
        BIGINT BudgetID PK
        BIGINT UserID FK "NOT NULL"
        BIGINT CategoryID FK "NOT NULL"
        DECIMAL MonthlyLimit "12,2; NOT NULL, CHECK greater than zero"
        INT BudgetMonth "NOT NULL, CHECK 1 to 12"
        INT BudgetYear "NOT NULL"
        VARCHAR LastAlertStatus "20; NOT NULL, CHECK status values"
    }

    NOTIFICATIONS {
        BIGINT NotificationID PK
        BIGINT UserID FK "NOT NULL"
        VARCHAR NotificationType "40; NOT NULL, CHECK allowed values"
        VARCHAR Title "120; NOT NULL"
        VARCHAR Message "500; NOT NULL"
        VARCHAR RelatedEntityType "30; NULL"
        BIGINT RelatedEntityID "NULL"
        DATETIME2 CreatedAt "NOT NULL"
        DATETIME2 ReadAt "NULL"
    }
```

2.1 How the Relationships Work
One user can create many categories
One user can record many transactions
One user can own many budgets
One category can classify many transactions
One category can receive many budgets, across different months
One user can receive many notifications, and each notification belongs to exactly one user

Every transaction and budget has to reference a category owned by the same user, which is enforced through a composite foreign key. Notifications point to their owning user, but their optional related-entity fields aren't foreign keys

3. Table Descriptions
3.1 Users

Holds the registered application users

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| UserID | BIGINT | PK, IDENTITY | Unique user identifier |
| FullName | VARCHAR(100) | NOT NULL | User's full name |
| Email | VARCHAR(150) | UNIQUE, NOT NULL | User's email address |
| PasswordHash | VARCHAR(255) | NOT NULL | Securely hashed password |
| Role | VARCHAR(20) | NOT NULL, CHECK | `USER` or `ADMIN` |
| CreatedAt | DATETIME2 | NOT NULL | Account creation timestamp |
| BudgetAlertsEnabled | BIT | NOT NULL, DEFAULT 1 | Budget alert preference |
| TransactionAlertsEnabled | BIT | NOT NULL, DEFAULT 1 | Transaction alert preference |
| DateFormat | VARCHAR(20) | NOT NULL, CHECK | `DD MMM YYYY`, `DD/MM/YYYY` or `YYYY-MM-DD` |

Business rules

Every user needs a unique email address
Passwords are stored as secure hashes, never plain text
New accounts default to USER, and the database check only allows USER and ADMIN
Admin privileges are handed out through authorised processes only
Alert preferences default to on and DateFormat defaults to DD MMM YYYY, with the migration restricting DateFormat to the supported values
3.2 Categories

Holds the financial categories each user creates
| Field | Data Type | Constraint | Description |
|---|---|---|---|
| CategoryID | BIGINT | PK, IDENTITY | Unique category identifier |
| UserID | BIGINT | FK, NOT NULL | Owner of the category |
| CategoryName | VARCHAR(100) | NOT NULL | Category name |
| CategoryType | VARCHAR(20) | NOT NULL, CHECK | `INCOME` or `EXPENSE` |

Business rules

Every category must belong to an existing user
CategoryType has to be INCOME or EXPENSE
Users can't touch categories that belong to other accounts
Category ownership has to hold up when transactions and budgets reference it

There's a composite unique constraint on:

(CategoryID, UserID)

A second unique constraint, added by category-unique-name.sql, stops a user from having two categories with the same name:

(UserID, CategoryName)

The first one is what lets other tables reference both values together to enforce ownership

3.3 Transactions

Holds individual income and expense records

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| TransactionID | BIGINT | PK, IDENTITY | Unique transaction identifier |
| UserID | BIGINT | FK, NOT NULL | Transaction owner |
| CategoryID | BIGINT | Composite FK, NOT NULL | Associated category |
| Amount | DECIMAL(12,2) | NOT NULL, CHECK > 0 | Transaction amount |
| TransactionDate | DATE | NOT NULL | Transaction date |
| Type | VARCHAR(20) | NOT NULL, CHECK | `INCOME` or `EXPENSE` |
| Note | VARCHAR(255) | NULL | Optional description |

Business rules

Amounts must be greater than zero (database check)
Type must be INCOME or EXPENSE (database check)
The transaction's Type must match its category's CategoryType (application validation, not a database constraint)
A transaction must reference a category owned by the same user
Users only manage their own transactions

Ownership enforcement

Transactions reference Categories through a composite foreign key:

Categories(CategoryID, UserID)

So a transaction can never point at another user's category

3.4 Budgets

Holds the monthly spending limits set on individual expense categories

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| BudgetID | BIGINT | PK, IDENTITY | Unique budget identifier |
| UserID | BIGINT | FK, NOT NULL | Budget owner |
| CategoryID | BIGINT | Composite FK, NOT NULL | Associated category |
| MonthlyLimit | DECIMAL(12,2) | NOT NULL, CHECK > 0 | Allocated monthly spending limit |
| BudgetMonth | INT | NOT NULL, CHECK 1–12 | Budget month |
| BudgetYear | INT | NOT NULL | Budget year |
| LastAlertStatus | VARCHAR(20) | NOT NULL, CHECK | `NORMAL`, `WARNING` or `EXCEEDED` |

Business rules

MonthlyLimit must be greater than zero (database check)
BudgetMonth must be between 1 and 12 (database check)
Budgets can only go on EXPENSE categories (application validation, not a database constraint)
A budget must reference a category owned by the same user
No duplicate budgets for the same category, month and year

Implemented unique constraint

(UserID, CategoryID, BudgetMonth, BudgetYear)

This is what blocks duplicate monthly allocations

LastAlertStatus comes from migration 06, defaults to NORMAL and is limited to the three status values above

3.5 Notifications

Holds persistent notifications for individual user

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| NotificationID | BIGINT | PK, IDENTITY | Unique notification identifier |
| UserID | BIGINT | FK, NOT NULL | Notification owner |
| NotificationType | VARCHAR(40) | NOT NULL, CHECK | Allowed notification event type |
| Title | VARCHAR(120) | NOT NULL | Notification heading |
| Message | VARCHAR(500) | NOT NULL | Notification detail |
| RelatedEntityType | VARCHAR(30) | NULL | Optional related record type |
| RelatedEntityID | BIGINT | NULL | Optional related record identifier |
| CreatedAt | DATETIME2 | NOT NULL | Creation timestamp; defaults to `SYSDATETIME()` |
| ReadAt | DATETIME2 | NULL | Read timestamp; null while unread |

Relationship and business rules

Each notification belongs to one existing user through FK_Notifications_Users
A user can have many notifications
NotificationType is limited to BUDGET_WARNING, BUDGET_EXCEEDED, TRANSACTION_CREATED, TRANSACTION_UPDATED or TRANSACTION_DELETED
RelatedEntityType and RelatedEntityID are optional, informational references, and the schema doesn't define a foreign key for them
4. Relationships and Constraints

| Relationship | Type | Explanation |
|---|---|---|
| Users → Categories | One-to-Many | Users can create multiple categories |
| Users → Transactions | One-to-Many | Users can record multiple transactions |
| Users → Budgets | One-to-Many | Users can create multiple budgets |
| Users → Notifications | One-to-Many | Each notification belongs to one user |
| Categories → Transactions | One-to-Many | Categories can classify multiple transactions |
| Categories → Budgets | One-to-Many | Categories can receive budgets across multiple months |

4.1 Composite Foreign Keys

To keep category ownership locked to the right user, the database uses composite foreign keys

Categories table

Unique constraint on:

(CategoryID, UserID)

Transactions table

Composite foreign key referencing:

Categories(CategoryID, UserID)

Budgets table

Same composite foreign key referencing:

Categories(CategoryID, UserID)

Together these make sure the UserID and CategoryID pair is always valid

The regular UserID foreign keys separately guarantee that every record belongs to a real user

4.2 Other Integrity Constraints

These are in place across the base schema and migration scripts:

Every table has a primary key
Email addresses are unique
Transaction amounts are positive
Monthly budget limits are positive
Category types are INCOME or EXPENSE
Transaction types are INCOME or EXPENSE
Budget months are between 1 and 12
No duplicate budgets for the same user, category, month and year
User roles are USER or ADMIN
User DateFormat is one of the supported formats
Budget LastAlertStatus and NotificationType only accept their allowed values
Foreign keys block invalid references
User and category ownership is enforced through composite foreign keys
5. Application-Level Validation

Some rules compare values across tables, and a plain SQL constraint can't do that, so the backend handles them

Transaction validation

When creating or updating a transaction, the application:

Identifies the authenticated user
Checks that the selected category belongs to that user
Fetches the category type
Compares it with the transaction type
Rejects the transaction if they don't match
Checks that the amount is greater than zero
Budget validation

When creating or updating a budget, the application:

Identifies the authenticated user
Checks that the selected category belongs to that user
Confirms the category type is Expense
Validates the monthly limit
Validates the budget month and year
Leans on the database unique constraint as the final guard against duplicate monthly budgets

These checks keep the financial records consistent and the reporting meaningful

6. Security Considerations

NVP LEDGER handles security at the application level through Spring Security

Passwords are stored with BCrypt hashing
Authentication is required for financial operations
Role-based access control separates Users from Admins
Users are limited to their own financial records through authenticated-user ownership checks
Composite foreign keys protect category ownership at the database level
Admins can see a read-only directory of registered account summaries
The admin directory doesn't expose financial records or aggregated financial data

Database constraints and backend authorisation work as a pair to protect user information

7. Conclusion

The implemented SQL Server schema covers the app's account, financial, preference and notification data

The four core entities handle user management, category organisation, transaction tracking and monthly budgeting, while the Notifications table stores user-owned account activity messages

Composite foreign keys stop transactions and budgets from referencing another user's categories. Unique constraints protect email addresses, per-user category names and monthly budget allocations

Database checks enforce value ranges and allowed enumerations, and application-level validation keeps transaction types in line with category types and limits budgets to expense categories

The schema is defined by NVPLedgerDB-CreateSchema.sql, extended by 06-add-settings-notifications.sql and supplemented by category-unique-name.sql