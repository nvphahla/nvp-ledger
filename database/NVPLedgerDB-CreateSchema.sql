USE NVPLedgerDB;
GO

-- Stop execution and roll back if any table creation fails.
SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

     -- USERS / Stores registered user accounts and their roles.
    CREATE TABLE dbo.Users (
        UserID BIGINT IDENTITY(1,1) NOT NULL,
        FullName VARCHAR(100) NOT NULL,
        Email VARCHAR(150) NOT NULL,
        PasswordHash VARCHAR(255) NOT NULL,
        Role VARCHAR(20) NOT NULL
            CONSTRAINT DF_Users_Role DEFAULT ('USER'),
        CreatedAt DATETIME2 NOT NULL
            CONSTRAINT DF_Users_CreatedAt DEFAULT (SYSDATETIME()),

        CONSTRAINT PK_Users
            PRIMARY KEY (UserID),

        CONSTRAINT UQ_Users_Email
            UNIQUE (Email),

        CONSTRAINT CK_Users_Role
            CHECK (Role IN ('USER', 'ADMIN'))
    );

    -- CATEGORIES,Each category belongs to one registered user.
    CREATE TABLE dbo.Categories (
        CategoryID BIGINT IDENTITY(1,1) NOT NULL,
        UserID BIGINT NOT NULL,
        CategoryName VARCHAR(100) NOT NULL,
        CategoryType VARCHAR(20) NOT NULL,

        CONSTRAINT PK_Categories
            PRIMARY KEY (CategoryID),

        -- Required for composite foreign keys from child tables.
        CONSTRAINT UQ_Categories_CategoryID_UserID
            UNIQUE (CategoryID, UserID),

        CONSTRAINT FK_Categories_Users
            FOREIGN KEY (UserID)
            REFERENCES dbo.Users(UserID),

        CONSTRAINT CK_Categories_CategoryType
            CHECK (CategoryType IN ('INCOME', 'EXPENSE'))
    );

    -- TRANSACTIONS, Stores income and expense records.
    CREATE TABLE dbo.Transactions (
        TransactionID BIGINT IDENTITY(1,1) NOT NULL,
        UserID BIGINT NOT NULL,
        CategoryID BIGINT NOT NULL,
        Amount DECIMAL(12,2) NOT NULL,
        TransactionDate DATE NOT NULL,
        Type VARCHAR(20) NOT NULL,
        Note VARCHAR(255) NULL,

        CONSTRAINT PK_Transactions
            PRIMARY KEY (TransactionID),

        CONSTRAINT FK_Transactions_Users
            FOREIGN KEY (UserID)
            REFERENCES dbo.Users(UserID),

        -- Ensures that the selected category belongs to  the same user who owns the transaction.
        CONSTRAINT FK_Transactions_CategoryOwner
            FOREIGN KEY (CategoryID, UserID)
            REFERENCES dbo.Categories(CategoryID, UserID),

        CONSTRAINT CK_Transactions_Amount
            CHECK (Amount > 0),

        CONSTRAINT CK_Transactions_Type
            CHECK (Type IN ('INCOME', 'EXPENSE'))
    );

    -- BUDGETS, Stores monthly spending limits for expense categories.
    CREATE TABLE dbo.Budgets (
        BudgetID BIGINT IDENTITY(1,1) NOT NULL,
        UserID BIGINT NOT NULL,
        CategoryID BIGINT NOT NULL,
        MonthlyLimit DECIMAL(12,2) NOT NULL,
        BudgetMonth INT NOT NULL,
        BudgetYear INT NOT NULL,

        CONSTRAINT PK_Budgets
            PRIMARY KEY (BudgetID),

        CONSTRAINT FK_Budgets_Users
            FOREIGN KEY (UserID)
            REFERENCES dbo.Users(UserID),

        -- Ensures that the selected category belongs to
        -- the same user who owns the budget.
        CONSTRAINT FK_Budgets_CategoryOwner
            FOREIGN KEY (CategoryID, UserID)
            REFERENCES dbo.Categories(CategoryID, UserID),

        -- A user can only have one budget per category
        -- for a particular month and year.
        CONSTRAINT UQ_Budgets_User_Category_Period
            UNIQUE (UserID, CategoryID, BudgetMonth, BudgetYear),

        CONSTRAINT CK_Budgets_MonthlyLimit
            CHECK (MonthlyLimit > 0),

        CONSTRAINT CK_Budgets_Month
            CHECK (BudgetMonth BETWEEN 1 AND 12)
    );

    COMMIT TRANSACTION;

    PRINT 'NVP LEDGER database schema created successfully.';

END TRY
BEGIN CATCH

    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;

END CATCH;
GO