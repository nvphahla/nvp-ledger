-- Apply manually as a database administrator after confirming the target database and principal.
-- This script is intentionally not executed by the application or build.
USE NVPLedgerDB;
GO

IF DATABASE_PRINCIPAL_ID(N'nvp_ledger_app') IS NULL
    THROW 50001, 'The application database user does not exist.', 1;

-- Remove the broad built-in roles previously granted by the setup script.
IF IS_ROLEMEMBER(N'db_datareader', N'nvp_ledger_app') = 1
    ALTER ROLE [db_datareader] DROP MEMBER [nvp_ledger_app];
IF IS_ROLEMEMBER(N'db_datawriter', N'nvp_ledger_app') = 1
    ALTER ROLE [db_datawriter] DROP MEMBER [nvp_ledger_app];

IF DATABASE_PRINCIPAL_ID(N'nvp_ledger_app_role') IS NULL
    CREATE ROLE [nvp_ledger_app_role];
IF IS_ROLEMEMBER(N'nvp_ledger_app_role', N'nvp_ledger_app') <> 1
    ALTER ROLE [nvp_ledger_app_role] ADD MEMBER [nvp_ledger_app];

-- Authentication and current-user lookup need only read access; registration inserts new accounts.
GRANT SELECT, INSERT ON OBJECT::dbo.Users TO [nvp_ledger_app_role];
GRANT SELECT, INSERT, UPDATE, DELETE ON OBJECT::dbo.Categories TO [nvp_ledger_app_role];
GRANT SELECT, INSERT, UPDATE, DELETE ON OBJECT::dbo.Transactions TO [nvp_ledger_app_role];
GRANT SELECT, INSERT, UPDATE, DELETE ON OBJECT::dbo.Budgets TO [nvp_ledger_app_role];
GO
