
-- Apply as a database administrator after the base schema and migration 06 are installed.
-- Migration 06 creates dbo.Notifications; this script stops before changing permissions if it is missing.

USE [NVPLedgerDB];
GO

-- Guard against running the grants in another database context.
IF DB_NAME() <> N'NVPLedgerDB'
BEGIN
    ;THROW 51001, 'This script must be run in NVPLedgerDB.', 1;
END;
GO

SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    -- Confirm that the expected application database user is present.
    IF NOT EXISTS (
        SELECT 1
        FROM sys.database_principals
        WHERE name = N'nvp_ledger_app'
          AND type = N'S'
          AND sid = SUSER_SID(N'nvp_ledger_app')
    )
    BEGIN
        ;THROW 51002, 'The application database user does not exist in NVPLedgerDB.', 1;
    END;

    -- Check every application table before changing roles or permissions.
    IF OBJECT_ID(N'dbo.Users', N'U') IS NULL
    BEGIN
        ;THROW 51003, 'Required table dbo.Users was not found.', 1;
    END;

    IF OBJECT_ID(N'dbo.Categories', N'U') IS NULL
    BEGIN
        ;THROW 51004, 'Required table dbo.Categories was not found.', 1;
    END;

    IF OBJECT_ID(N'dbo.Transactions', N'U') IS NULL
    BEGIN
        ;THROW 51005, 'Required table dbo.Transactions was not found.', 1;
    END;

    IF OBJECT_ID(N'dbo.Budgets', N'U') IS NULL
    BEGIN
        ;THROW 51006, 'Required table dbo.Budgets was not found.', 1;
    END;

    IF OBJECT_ID(N'dbo.Notifications', N'U') IS NULL
    BEGIN
        ;THROW 51007, 'Required table dbo.Notifications is missing; apply migration 06 first.', 1;
    END;

    -- Remove broad built-in roles so access stays limited to the grants below.
    IF IS_ROLEMEMBER(N'db_owner', N'nvp_ledger_app') = 1
        ALTER ROLE [db_owner] DROP MEMBER [nvp_ledger_app];

    IF IS_ROLEMEMBER(N'db_datareader', N'nvp_ledger_app') = 1
        ALTER ROLE [db_datareader] DROP MEMBER [nvp_ledger_app];

    IF IS_ROLEMEMBER(N'db_datawriter', N'nvp_ledger_app') = 1
        ALTER ROLE [db_datawriter] DROP MEMBER [nvp_ledger_app];

    -- Reuse one narrow application role; fail instead of using a same-named non-role principal.
    IF DATABASE_PRINCIPAL_ID(N'nvp_ledger_app_role') IS NOT NULL
       AND NOT EXISTS (
           SELECT 1
           FROM sys.database_principals
           WHERE name = N'nvp_ledger_app_role'
             AND type = N'R'
       )
    BEGIN
        ;THROW 51008, 'nvp_ledger_app_role exists but is not a database role.', 1;
    END;

    IF DATABASE_PRINCIPAL_ID(N'nvp_ledger_app_role') IS NULL
        CREATE ROLE [nvp_ledger_app_role];

    IF IS_ROLEMEMBER(N'nvp_ledger_app_role', N'nvp_ledger_app') <> 1
        ALTER ROLE [nvp_ledger_app_role] ADD MEMBER [nvp_ledger_app];

    -- Account access:
    -- Authentication and account pages require SELECT.
    -- Registration requires INSERT, including the initial USER role.
    -- Existing account updates are restricted to explicitly permitted columns.
    GRANT SELECT, INSERT
        ON OBJECT::dbo.Users
        TO [nvp_ledger_app_role];

    -- Remove any previous table-wide UPDATE grant on Users from this role.
    REVOKE UPDATE
        ON OBJECT::dbo.Users
        FROM [nvp_ledger_app_role];

    -- Permit normal account updates but never updates to the Role column.
    GRANT UPDATE (
        FullName,
        PasswordHash,
        BudgetAlertsEnabled,
        TransactionAlertsEnabled,
        DateFormat
    )
        ON OBJECT::dbo.Users
        TO [nvp_ledger_app_role];

    -- Financial access: owner-scoped application operations.
    GRANT SELECT, INSERT, UPDATE, DELETE
        ON OBJECT::dbo.Categories
        TO [nvp_ledger_app_role];

    GRANT SELECT, INSERT, UPDATE, DELETE
        ON OBJECT::dbo.Transactions
        TO [nvp_ledger_app_role];

    GRANT SELECT, INSERT, UPDATE, DELETE
        ON OBJECT::dbo.Budgets
        TO [nvp_ledger_app_role];

    -- Inbox access: notifications are read, created, marked read and updated.
    GRANT SELECT, INSERT, UPDATE
        ON OBJECT::dbo.Notifications
        TO [nvp_ledger_app_role];

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;

    THROW;
END CATCH;
GO
