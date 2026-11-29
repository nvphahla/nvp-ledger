-- Demo-only rows for a local NVP LEDGER walkthrough.
-- Run after 01-create-database.sql, NVPLedgerDB-CreateSchema.sql,
-- category-unique-name.sql, and 06-add-settings-notifications.sql.
-- Configure the SQL application user with 04-create-app-login.sql and 05-configure-app-user.sql;
-- run this seed under an authorized setup login after that configuration.
-- The two BCrypt hashes are generated with PasswordConfig's BCryptPasswordEncoder.
-- Local plain-text credentials are kept only in ignored database/demo-credentials.local.txt.
USE [NVPLedgerDB];
GO

IF DB_NAME() <> N'NVPLedgerDB'
BEGIN
    ;THROW 51100, 'This seed must be run in NVPLedgerDB.', 1;
END;
GO

-- Fail before inserting anything if the base schema or migration 06 is incomplete.
IF OBJECT_ID(N'dbo.Users', N'U') IS NULL
BEGIN
    ;THROW 51101, 'Required table dbo.Users is missing; create the base schema first.', 1;
END;
IF OBJECT_ID(N'dbo.Categories', N'U') IS NULL
BEGIN
    ;THROW 51102, 'Required table dbo.Categories is missing; create the base schema first.', 1;
END;
IF OBJECT_ID(N'dbo.Transactions', N'U') IS NULL
BEGIN
    ;THROW 51103, 'Required table dbo.Transactions is missing; create the base schema first.', 1;
END;
IF OBJECT_ID(N'dbo.Budgets', N'U') IS NULL
BEGIN
    ;THROW 51104, 'Required table dbo.Budgets is missing; create the base schema first.', 1;
END;
IF OBJECT_ID(N'dbo.Notifications', N'U') IS NULL
BEGIN
    ;THROW 51105, 'dbo.Notifications is missing; apply migration 06 first.', 1;
END;
IF COL_LENGTH(N'dbo.Users', N'BudgetAlertsEnabled') IS NULL
   OR COL_LENGTH(N'dbo.Users', N'TransactionAlertsEnabled') IS NULL
   OR COL_LENGTH(N'dbo.Users', N'DateFormat') IS NULL
   OR COL_LENGTH(N'dbo.Budgets', N'LastAlertStatus') IS NULL
BEGIN
    ;THROW 51106, 'Migration 06 account and budget columns are missing.', 1;
END;
IF NOT EXISTS (
    SELECT 1
    FROM sys.key_constraints
    WHERE name = N'UQ_Categories_UserID_CategoryName'
      AND parent_object_id = OBJECT_ID(N'dbo.Categories', N'U')
      AND type = N'UQ'
)
BEGIN
    ;THROW 51107, 'Apply category-unique-name.sql before seeding demo categories.', 1;
END;
GO

SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;

    DECLARE @DemoUserEmail VARCHAR(150) = 'demo.user@nvp-ledger.example';
    DECLARE @DemoUser2Email VARCHAR(150) = 'demo.user2@nvp-ledger.example';
    DECLARE @DemoUserHash VARCHAR(255) = '$2a$10$DFmdWuunoYOgWmBjy15xPuYfncKg1netJ5WCf01vu.WXltUfS0Ruu';
    DECLARE @DemoUser2Hash VARCHAR(255) = '$2a$10$pDpOXrgRSkUy7f3SM8lZF.oA/87CGcRwpg3fXspSX3dFeGLh9FMZe';

    -- An earlier seed version used this reserved address for a demo ADMIN.
    -- Never convert or delete that existing account here; stop for a clean demo setup instead.
    IF EXISTS (SELECT 1 FROM dbo.Users WHERE Email = 'demo.admin@nvp-ledger.example')
    BEGIN
        ;THROW 51117, 'A legacy demo ADMIN account exists; this seed will not modify or delete it.', 1;
    END;

    -- These reserved demo addresses must not be repurposed for another account.
    -- Existing seeded accounts are left untouched; a conflict stops the whole seed safely.
    IF EXISTS (
        SELECT 1
        FROM dbo.Users
        WHERE (Email = @DemoUserEmail AND (
                    FullName <> 'NVP Demo User'
                    OR Role <> 'USER'
                    OR CONVERT(VARBINARY(255), PasswordHash) <> CONVERT(VARBINARY(255), @DemoUserHash)))
           OR (Email = @DemoUser2Email AND (
                    FullName <> 'NVP Demo User 2'
                    OR Role <> 'USER'
                    OR CONVERT(VARBINARY(255), PasswordHash) <> CONVERT(VARBINARY(255), @DemoUser2Hash)))
    )
    BEGIN
        ;THROW 51108, 'A reserved demo email already belongs to a different account; no rows were changed.', 1;
    END;

    IF NOT EXISTS (SELECT 1 FROM dbo.Users WITH (UPDLOCK, HOLDLOCK) WHERE Email = @DemoUserEmail)
    BEGIN
        INSERT INTO dbo.Users
            (FullName, Email, PasswordHash, Role, CreatedAt,
             BudgetAlertsEnabled, TransactionAlertsEnabled, DateFormat)
        VALUES
            ('NVP Demo User', @DemoUserEmail, @DemoUserHash, 'USER', SYSDATETIME(),
             1, 1, 'DD MMM YYYY');
    END;

    IF NOT EXISTS (SELECT 1 FROM dbo.Users WITH (UPDLOCK, HOLDLOCK) WHERE Email = @DemoUser2Email)
    BEGIN
        INSERT INTO dbo.Users
            (FullName, Email, PasswordHash, Role, CreatedAt,
             BudgetAlertsEnabled, TransactionAlertsEnabled, DateFormat)
        VALUES
            ('NVP Demo User 2', @DemoUser2Email, @DemoUser2Hash, 'USER', SYSDATETIME(),
             1, 1, 'DD MMM YYYY');
    END;

    DECLARE @DemoAccounts TABLE (
        DemoKey VARCHAR(10) NOT NULL PRIMARY KEY,
        UserID BIGINT NOT NULL UNIQUE
    );

    INSERT INTO @DemoAccounts (DemoKey, UserID)
    SELECT 'USER', UserID FROM dbo.Users WHERE Email = @DemoUserEmail
    UNION ALL
    SELECT 'USER2', UserID FROM dbo.Users WHERE Email = @DemoUser2Email;

    IF (SELECT COUNT(*) FROM @DemoAccounts) <> 2
    BEGIN
        ;THROW 51109, 'Could not resolve both demo accounts; no seed transaction was committed.', 1;
    END;

    DECLARE @DemoMonth INT = 11;
    DECLARE @DemoYear INT = 2026;

    DECLARE @CategorySeed TABLE (
        DemoKey VARCHAR(10) NOT NULL,
        CategoryName VARCHAR(100) NOT NULL,
        CategoryType VARCHAR(20) NOT NULL
    );

    INSERT INTO @CategorySeed (DemoKey, CategoryName, CategoryType)
    VALUES
        ('USER', 'Salary', 'INCOME'),
        ('USER', 'Freelance', 'INCOME'),
        ('USER', 'Housing', 'EXPENSE'),
        ('USER', 'Groceries', 'EXPENSE'),
        ('USER', 'Transport', 'EXPENSE'),
        ('USER', 'Utilities', 'EXPENSE'),
        ('USER', 'Dining', 'EXPENSE'),
        ('USER2', 'Consulting', 'INCOME'),
        ('USER2', 'Rental Income', 'INCOME'),
        ('USER2', 'Home Office', 'EXPENSE'),
        ('USER2', 'Travel', 'EXPENSE'),
        ('USER2', 'Household', 'EXPENSE'),
        ('USER2', 'Groceries', 'EXPENSE'),
        ('USER2', 'Software', 'EXPENSE');

    -- Do not silently reuse a category with the wrong income/expense type.
    IF EXISTS (
        SELECT 1
        FROM @CategorySeed s
        JOIN @DemoAccounts a ON a.DemoKey = s.DemoKey
        JOIN dbo.Categories c ON c.UserID = a.UserID AND c.CategoryName = s.CategoryName
        WHERE c.CategoryType <> s.CategoryType
    )
    BEGIN
        ;THROW 51110, 'A demo category name already exists with a different type; no rows were changed.', 1;
    END;

    INSERT INTO dbo.Categories (UserID, CategoryName, CategoryType)
    SELECT a.UserID, s.CategoryName, s.CategoryType
    FROM @CategorySeed s
    JOIN @DemoAccounts a ON a.DemoKey = s.DemoKey
    WHERE NOT EXISTS (
        SELECT 1
        FROM dbo.Categories c WITH (UPDLOCK, HOLDLOCK)
        WHERE c.UserID = a.UserID AND c.CategoryName = s.CategoryName
    );

    DECLARE @DemoCategories TABLE (
        DemoKey VARCHAR(10) NOT NULL,
        UserID BIGINT NOT NULL,
        CategoryID BIGINT NOT NULL,
        CategoryName VARCHAR(100) NOT NULL,
        CategoryType VARCHAR(20) NOT NULL,
        PRIMARY KEY (DemoKey, CategoryName)
    );

    INSERT INTO @DemoCategories (DemoKey, UserID, CategoryID, CategoryName, CategoryType)
    SELECT s.DemoKey, a.UserID, c.CategoryID, c.CategoryName, c.CategoryType
    FROM @CategorySeed s
    JOIN @DemoAccounts a ON a.DemoKey = s.DemoKey
    JOIN dbo.Categories c ON c.UserID = a.UserID AND c.CategoryName = s.CategoryName;

    IF (SELECT COUNT(*) FROM @DemoCategories) <> (SELECT COUNT(*) FROM @CategorySeed)
    BEGIN
        ;THROW 51111, 'Could not resolve every demo category; no seed transaction was committed.', 1;
    END;

    DECLARE @TransactionSeed TABLE (
        DemoKey VARCHAR(10) NOT NULL,
        CategoryName VARCHAR(100) NOT NULL,
        TransactionDate DATE NOT NULL,
        TransactionType VARCHAR(20) NOT NULL,
        Amount DECIMAL(12,2) NOT NULL,
        Note VARCHAR(255) NOT NULL
    );

    INSERT INTO @TransactionSeed (DemoKey, CategoryName, TransactionDate, TransactionType, Amount, Note)
    VALUES
        ('USER', 'Salary', '2026-11-18', 'INCOME', 28500.00, 'NVP demo seed 2026-11 | monthly salary'),
        ('USER', 'Freelance', '2026-11-11', 'INCOME', 4800.00, 'NVP demo seed 2026-11 | freelance work'),
        ('USER', 'Housing', '2026-11-01', 'EXPENSE', 12500.00, 'NVP demo seed 2026-11 | rent'),
        ('USER', 'Groceries', '2026-11-03', 'EXPENSE', 2450.00, 'NVP demo seed 2026-11 | weekly groceries 1'),
        ('USER', 'Groceries', '2026-11-13', 'EXPENSE', 1850.00, 'NVP demo seed 2026-11 | weekly groceries 2'),
        ('USER', 'Groceries', '2026-11-22', 'EXPENSE', 2150.00, 'NVP demo seed 2026-11 | weekly groceries 3'),
        ('USER', 'Transport', '2026-11-05', 'EXPENSE', 1150.00, 'NVP demo seed 2026-11 | transport'),
        ('USER', 'Transport', '2026-11-19', 'EXPENSE', 820.00, 'NVP demo seed 2026-11 | fuel'),
        ('USER', 'Utilities', '2026-11-08', 'EXPENSE', 1760.00, 'NVP demo seed 2026-11 | utilities'),
        ('USER', 'Dining', '2026-11-23', 'EXPENSE', 980.00, 'NVP demo seed 2026-11 | dining'),
        ('USER2', 'Consulting', '2026-11-04', 'INCOME', 42000.00, 'NVP demo seed 2026-11 | consulting income'),
        ('USER2', 'Rental Income', '2026-11-15', 'INCOME', 9500.00, 'NVP demo seed 2026-11 | rental income'),
        ('USER2', 'Home Office', '2026-11-02', 'EXPENSE', 7200.00, 'NVP demo seed 2026-11 | home office'),
        ('USER2', 'Travel', '2026-11-07', 'EXPENSE', 3100.00, 'NVP demo seed 2026-11 | travel'),
        ('USER2', 'Household', '2026-11-10', 'EXPENSE', 2300.00, 'NVP demo seed 2026-11 | household'),
        ('USER2', 'Groceries', '2026-11-20', 'EXPENSE', 3400.00, 'NVP demo seed 2026-11 | groceries'),
        ('USER2', 'Software', '2026-11-24', 'EXPENSE', 1250.00, 'NVP demo seed 2026-11 | software');

    IF EXISTS (
        SELECT 1
        FROM @TransactionSeed s
        JOIN @DemoCategories c ON c.DemoKey = s.DemoKey AND c.CategoryName = s.CategoryName
        WHERE c.CategoryType <> s.TransactionType
    )
    BEGIN
        ;THROW 51114, 'A demo transaction type does not match its category type.', 1;
    END;

    -- Treat the owner and stable note as the transaction seed key. A reused note with
    -- different financial details is a conflict, not a row that can be silently skipped.
    IF EXISTS (
        SELECT 1
        FROM @TransactionSeed s
        JOIN @DemoCategories c
            ON c.DemoKey = s.DemoKey
           AND c.CategoryName = s.CategoryName
        JOIN dbo.Transactions t WITH (UPDLOCK, HOLDLOCK)
            ON t.UserID = c.UserID
           AND t.Note = s.Note
        WHERE t.CategoryID <> c.CategoryID
           OR t.Amount <> s.Amount
           OR t.TransactionDate <> s.TransactionDate
           OR t.[Type] <> s.TransactionType
           OR (t.Note IS NULL AND s.Note IS NOT NULL)
           OR (t.Note IS NOT NULL AND s.Note IS NULL)
           OR (t.Note IS NOT NULL AND s.Note IS NOT NULL
               AND CONVERT(VARBINARY(255), t.Note) <> CONVERT(VARBINARY(255), s.Note))
    )
    BEGIN
        ;THROW 51115, 'A transaction uses a reserved demo seed note with different data; no seed changes were committed.', 1;
    END;

    -- Exact seed rows are left alone; missing rows are inserted below.
    INSERT INTO dbo.Transactions (UserID, CategoryID, Amount, TransactionDate, [Type], Note)
    SELECT c.UserID, c.CategoryID, s.Amount, s.TransactionDate, s.TransactionType, s.Note
    FROM @TransactionSeed s
    JOIN @DemoCategories c ON c.DemoKey = s.DemoKey AND c.CategoryName = s.CategoryName
    WHERE NOT EXISTS (
        SELECT 1
        FROM dbo.Transactions t WITH (UPDLOCK, HOLDLOCK)
        WHERE t.UserID = c.UserID AND t.Note = s.Note
    );

    DECLARE @BudgetSeed TABLE (
        DemoKey VARCHAR(10) NOT NULL,
        CategoryName VARCHAR(100) NOT NULL,
        MonthlyLimit DECIMAL(12,2) NOT NULL,
        LastAlertStatus VARCHAR(20) NOT NULL
    );

    INSERT INTO @BudgetSeed (DemoKey, CategoryName, MonthlyLimit, LastAlertStatus)
    VALUES
        ('USER', 'Housing', 14000.00, 'WARNING'),
        ('USER', 'Groceries', 8000.00, 'WARNING'),
        ('USER', 'Transport', 2500.00, 'NORMAL'),
        ('USER', 'Utilities', 2000.00, 'WARNING'),
        ('USER', 'Dining', 1500.00, 'NORMAL'),
        ('USER2', 'Home Office', 8000.00, 'WARNING'),
        ('USER2', 'Travel', 4000.00, 'NORMAL'),
        ('USER2', 'Household', 2800.00, 'WARNING'),
        ('USER2', 'Groceries', 5000.00, 'NORMAL'),
        ('USER2', 'Software', 1800.00, 'NORMAL');

    -- The API only permits budgets for expense categories.
    IF EXISTS (
        SELECT 1
        FROM @BudgetSeed s
        JOIN @DemoCategories c ON c.DemoKey = s.DemoKey AND c.CategoryName = s.CategoryName
        WHERE c.CategoryType <> 'EXPENSE'
    )
    BEGIN
        ;THROW 51112, 'A demo budget category is not an expense category.', 1;
    END;

    -- Budget identity is owner, category, and period. Do not overwrite a budget
    -- at that identity if its demonstration limit or alert status has changed.
    IF EXISTS (
        SELECT 1
        FROM @BudgetSeed s
        JOIN @DemoCategories c
            ON c.DemoKey = s.DemoKey
           AND c.CategoryName = s.CategoryName
        JOIN dbo.Budgets b WITH (UPDLOCK, HOLDLOCK)
            ON b.UserID = c.UserID
           AND b.CategoryID = c.CategoryID
           AND b.BudgetMonth = @DemoMonth
           AND b.BudgetYear = @DemoYear
        WHERE b.MonthlyLimit <> s.MonthlyLimit
           OR b.LastAlertStatus <> s.LastAlertStatus
    )
    BEGIN
        ;THROW 51116, 'A budget at a reserved demo identity has different values; no seed changes were committed.', 1;
    END;

    -- Each budget refers to an owned expense category and the fixed demo month.
    INSERT INTO dbo.Budgets (UserID, CategoryID, MonthlyLimit, BudgetMonth, BudgetYear, LastAlertStatus)
    SELECT c.UserID, c.CategoryID, s.MonthlyLimit, @DemoMonth, @DemoYear, s.LastAlertStatus
    FROM @BudgetSeed s
    JOIN @DemoCategories c ON c.DemoKey = s.DemoKey AND c.CategoryName = s.CategoryName
    WHERE c.CategoryType = 'EXPENSE'
      AND NOT EXISTS (
          SELECT 1
          FROM dbo.Budgets b WITH (UPDLOCK, HOLDLOCK)
          WHERE b.UserID = c.UserID
            AND b.CategoryID = c.CategoryID
            AND b.BudgetMonth = @DemoMonth
            AND b.BudgetYear = @DemoYear
      );

    IF EXISTS (
        SELECT 1
        FROM @BudgetSeed s
        JOIN @DemoCategories c ON c.DemoKey = s.DemoKey AND c.CategoryName = s.CategoryName
        WHERE NOT EXISTS (
            SELECT 1
            FROM dbo.Budgets b
            WHERE b.UserID = c.UserID
              AND b.CategoryID = c.CategoryID
              AND b.BudgetMonth = @DemoMonth
              AND b.BudgetYear = @DemoYear
              AND b.MonthlyLimit = s.MonthlyLimit
              AND b.LastAlertStatus = s.LastAlertStatus
        )
    )
    BEGIN
        ;THROW 51113, 'Could not resolve every demo budget; the seed was rolled back.', 1;
    END;

    COMMIT TRANSACTION;
    PRINT 'NVP LEDGER demo accounts and sample financial data are ready for November 2026.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
