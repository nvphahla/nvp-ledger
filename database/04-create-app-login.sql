-- Provision the application login from SQLCMD mode.
-- Supply NVP_LEDGER_DB_PASSWORD from a secure local input; never save the value in this file.
CREATE LOGIN nvp_ledger_app
WITH PASSWORD = '$(NVP_LEDGER_DB_PASSWORD)',
     CHECK_POLICY = ON;
GO

USE NVPLedgerDB;
GO

IF DATABASE_PRINCIPAL_ID(N'nvp_ledger_app') IS NULL
BEGIN
    CREATE USER nvp_ledger_app FOR LOGIN nvp_ledger_app;
END;
GO
