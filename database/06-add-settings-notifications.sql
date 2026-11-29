USE NVPLedgerDB;
GO

-- Additive upgrade for account preferences and the persistent notification inbox.
-- This script is intentionally not executed by the application or this task.
SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;

    IF COL_LENGTH('dbo.Users', 'BudgetAlertsEnabled') IS NULL
        ALTER TABLE dbo.Users ADD BudgetAlertsEnabled BIT NOT NULL
            CONSTRAINT DF_Users_BudgetAlertsEnabled DEFAULT (1) WITH VALUES;
    IF COL_LENGTH('dbo.Users', 'TransactionAlertsEnabled') IS NULL
        ALTER TABLE dbo.Users ADD TransactionAlertsEnabled BIT NOT NULL
            CONSTRAINT DF_Users_TransactionAlertsEnabled DEFAULT (1) WITH VALUES;
    IF COL_LENGTH('dbo.Users', 'DateFormat') IS NULL
        ALTER TABLE dbo.Users ADD DateFormat VARCHAR(20) NOT NULL
            CONSTRAINT DF_Users_DateFormat DEFAULT ('DD MMM YYYY') WITH VALUES;

    IF NOT EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE name = 'CK_Users_DateFormat'
          AND parent_object_id = OBJECT_ID('dbo.Users', 'U')
    )
        EXEC sys.sp_executesql N'ALTER TABLE dbo.Users ADD CONSTRAINT CK_Users_DateFormat
            CHECK (DateFormat IN (''DD MMM YYYY'', ''DD/MM/YYYY'', ''YYYY-MM-DD''));';

    IF COL_LENGTH('dbo.Budgets', 'LastAlertStatus') IS NULL
        ALTER TABLE dbo.Budgets ADD LastAlertStatus VARCHAR(20) NOT NULL
            CONSTRAINT DF_Budgets_LastAlertStatus DEFAULT ('NORMAL') WITH VALUES;
    IF NOT EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE name = 'CK_Budgets_LastAlertStatus'
          AND parent_object_id = OBJECT_ID('dbo.Budgets', 'U')
    )
        EXEC sys.sp_executesql N'ALTER TABLE dbo.Budgets ADD CONSTRAINT CK_Budgets_LastAlertStatus
            CHECK (LastAlertStatus IN (''NORMAL'', ''WARNING'', ''EXCEEDED''));';

    IF OBJECT_ID('dbo.Notifications', 'U') IS NULL
    BEGIN
        CREATE TABLE dbo.Notifications (
            NotificationID BIGINT IDENTITY(1,1) NOT NULL,
            UserID BIGINT NOT NULL,
            NotificationType VARCHAR(40) NOT NULL,
            Title VARCHAR(120) NOT NULL,
            Message VARCHAR(500) NOT NULL,
            RelatedEntityType VARCHAR(30) NULL,
            RelatedEntityID BIGINT NULL,
            CreatedAt DATETIME2 NOT NULL CONSTRAINT DF_Notifications_CreatedAt DEFAULT (SYSDATETIME()),
            ReadAt DATETIME2 NULL,
            CONSTRAINT PK_Notifications PRIMARY KEY (NotificationID),
            CONSTRAINT FK_Notifications_Users FOREIGN KEY (UserID) REFERENCES dbo.Users(UserID),
            CONSTRAINT CK_Notifications_Type CHECK (NotificationType IN
                ('BUDGET_WARNING', 'BUDGET_EXCEEDED', 'TRANSACTION_CREATED', 'TRANSACTION_UPDATED', 'TRANSACTION_DELETED'))
        );
    END;

    IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_Notifications_User_ReadAt_CreatedAt'
                   AND object_id = OBJECT_ID('dbo.Notifications'))
        CREATE INDEX IX_Notifications_User_ReadAt_CreatedAt
            ON dbo.Notifications (UserID, ReadAt, CreatedAt DESC, NotificationID DESC);

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
