# NVP LEDGER
## Database Entity Relationship Design (ERD)

**Database Name:** BudgetWiseDB  
**Database Type:** Microsoft SQL Server  
**Design Version:** 1.1  
**Status:** Proposed – Week 1 Design

---

## 1. Database Overview

NVP LEDGER will use a relational database consisting of four core entities:

1. Users
2. Categories
3. Transactions
4. Budgets

The database will store user account information, financial categories, income and expense records, and monthly budget allocations.

Primary keys, foreign keys, composite foreign keys and unique constraints will establish relationships and maintain referential integrity.

The design will also enforce user-level data ownership to prevent users from associating their financial records with categories belonging to other accounts.

## 2. Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : creates
    USERS ||--o{ TRANSACTIONS : records
    USERS ||--o{ BUDGETS : owns
    CATEGORIES ||--o{ TRANSACTIONS : classifies
    CATEGORIES ||--o{ BUDGETS : receives

    USERS {
        BIGINT UserID PK
        VARCHAR FullName
        VARCHAR Email UK
        VARCHAR PasswordHash
        VARCHAR Role
        DATETIME2 CreatedAt
    }

       CATEGORIES {
        BIGINT CategoryID PK
        BIGINT UserID FK
        VARCHAR CategoryName
        VARCHAR CategoryType
      
    }

    TRANSACTIONS {
        BIGINT TransactionID PK
        BIGINT UserID FK
        BIGINT CategoryID FK
        DECIMAL Amount
        DATE TransactionDate
        VARCHAR Type
        VARCHAR Note
    }

    BUDGETS {
        BIGINT BudgetID PK
        BIGINT UserID FK
        BIGINT CategoryID FK
        DECIMAL MonthlyLimit
        INT BudgetMonth
        INT BudgetYear
    }
```

### 2.1 Relationship Explanation

- One user can create multiple categories.
- One user can record multiple transactions.
- One user can own multiple budgets.
- One category can classify multiple transactions.
- One category can receive multiple budgets across different months.

Each transaction and budget must reference a category belonging to the same user.

## 3. Table Descriptions

### 3.1 Users

Stores information about registered application users.

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| UserID | BIGINT | PK, IDENTITY | Unique user identifier |
| FullName | VARCHAR(100) | NOT NULL | User's full name |
| Email | VARCHAR(150) | UNIQUE, NOT NULL | User's email address |
| PasswordHash | VARCHAR(255) | NOT NULL | Securely hashed password |
| Role | VARCHAR(20) | NOT NULL | User or Admin |
| CreatedAt | DATETIME2 | NOT NULL | Account creation timestamp |

**Business rules:**
- Every user must have a unique email address.
- Passwords must be securely hashed.
- The default account role will be User.
- Administrative privileges must only be assigned through authorised processes.

### 3.2 Categories

Stores financial categories created by individual users.

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| CategoryID | BIGINT | PK, IDENTITY | Unique category identifier |
| UserID | BIGINT | FK, NOT NULL | Owner of the category |
| CategoryName | VARCHAR(100) | NOT NULL | Category name |
| CategoryType | VARCHAR(20) | NOT NULL | Income or Expense |

**Business rules:**
- Every category must belong to an existing user.
- CategoryType must be either Income or Expense.
- Users cannot access categories belonging to other accounts.
- Category ownership must be preserved when referenced by transactions and budgets.

A composite unique constraint will be established on:

`(CategoryID, UserID)`

This allows other tables to reference both values together to enforce ownership.

### 3.3 Transactions

Stores individual income and expense records.

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| TransactionID | BIGINT | PK, IDENTITY | Unique transaction identifier |
| UserID | BIGINT | FK, NOT NULL | Transaction owner |
| CategoryID | BIGINT | Composite FK, NOT NULL | Associated category |
| Amount | DECIMAL(12,2) | NOT NULL | Transaction amount |
| TransactionDate | DATE | NOT NULL | Transaction date |
| Type | VARCHAR(20) | NOT NULL | Income or Expense |
| Note | VARCHAR(255) | NULL | Optional description |

**Business rules:**
- Transaction amounts must be greater than zero.
- Transaction Type must be Income or Expense.
- The transaction's Type must match its associated CategoryType.
- A transaction must reference a category belonging to the same user.
- Users must only manage their own transactions.

**Ownership enforcement:**

The Transactions table will reference Categories through a composite foreign key:

`(CategoryID, UserID)`

This ensures that a transaction cannot reference a category belonging to another user.

### 3.4 Budgets

Stores monthly spending limits assigned to individual expense categories.

| Field | Data Type | Constraint | Description |
|---|---|---|---|
| BudgetID | BIGINT | PK, IDENTITY | Unique budget identifier |
| UserID | BIGINT | FK, NOT NULL | Budget owner |
| CategoryID | BIGINT | Composite FK, NOT NULL | Associated category |
| MonthlyLimit | DECIMAL(12,2) | NOT NULL | Allocated monthly spending limit |
| BudgetMonth | INT | NOT NULL | Budget month (1–12) |
| BudgetYear | INT | NOT NULL | Budget year |

**Business rules:**
- MonthlyLimit must be greater than zero.
- BudgetMonth must be between 1 and 12.
- Budgets can only be assigned to Expense categories.
- A budget must reference a category belonging to the same user.
- A user cannot create duplicate budgets for the same category, month and year.

**Unique constraint:**

`(UserID, CategoryID, BudgetMonth, BudgetYear)`

This prevents duplicate monthly budget allocations.

## 4. Database Relationships and Constraints

| Relationship | Type | Explanation |
|---|---|---|
| Users → Categories | One-to-Many | Users can create multiple categories. |
| Users → Transactions | One-to-Many | Users can record multiple transactions. |
| Users → Budgets | One-to-Many | Users can create multiple budgets. |
| Categories → Transactions | One-to-Many | Categories can classify multiple transactions. |
| Categories → Budgets | One-to-Many | Categories can receive budgets across multiple months. |

### 4.1 Composite Foreign Key Constraints

To maintain user-level ownership, the database will implement composite foreign keys.

**Categories table:**

A unique constraint will be created on:

`(CategoryID, UserID)`

**Transactions table:**

The composite foreign key will reference:

`Categories(CategoryID, UserID)`

**Budgets table:**

The composite foreign key will also reference:

`Categories(CategoryID, UserID)`

This ensures that the UserID and CategoryID combination is valid.

The existing UserID foreign keys will independently ensure that each record belongs to an existing user.

### 4.2 Additional Integrity Constraints

The following constraints will be implemented:

- Every table must have a primary key.
- Email addresses must be unique.
- Transaction amounts must be positive.
- Monthly budget limits must be positive.
- Category types must be Income or Expense.
- Transaction types must be Income or Expense.
- Budget months must be between 1 and 12.
- Budget records must not be duplicated for the same user, category, month and year.
- Foreign keys must prevent invalid references.
- User and category ownership must be enforced through composite foreign keys.

## 5. Application-Level Validation Rules

Certain business rules involve comparing values across related tables and will be enforced by the backend application.

### Transaction validation

When creating or updating a transaction, the application must:

1. Identify the authenticated user.
2. Verify that the selected category belongs to that user.
3. Retrieve the category type.
4. Compare the category type with the transaction type.
5. Reject the transaction if the types do not match.
6. Validate that the transaction amount is greater than zero.

### Budget validation

When creating or updating a budget, the application must:

1. Identify the authenticated user.
2. Verify that the selected category belongs to that user.
3. Confirm that the category type is Expense.
4. Validate the monthly spending limit.
5. Validate the budget month and year.
6. Prevent duplicate monthly budgets.

These validations will help maintain consistent financial records and meaningful reporting.

## 6. Security Considerations

NVP LEDGER will implement application-level security using Spring Security.

The following security measures will be implemented:

- Passwords will be stored using secure password hashing.
- Authentication will be required for financial operations.
- Role-based access control will distinguish Users and Admins.
- Users will only access their own financial records.
- Composite foreign keys will protect category ownership at database level.
- Administrative users will access aggregated system usage statistics only.
- Administrators will not have access to individual users' financial transactions.

Database integrity constraints and backend authorisation will work together to protect user information.

## 7. Conclusion

The refined NVP LEDGER database design provides a structured foundation for the application's financial management functionality.

The four core tables support user management, category organisation, transaction tracking and monthly budgeting.

The addition of composite foreign keys strengthens data ownership enforcement, while unique constraints prevent duplicate budget allocations.

Application-level validation will maintain consistency between transaction types, category types and budget eligibility.

The design will be translated into a Microsoft SQL Server schema during the implementation phase in Week 2.

Further refinements may be introduced during development where necessary.