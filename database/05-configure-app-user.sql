-- Create a database user linked to the server login
CREATE USER nvp_ledger_app
FOR LOGIN nvp_ledger_app;
GO

-- Allows the application to read database records
ALTER ROLE db_datareader
ADD MEMBER nvp_ledger_app;
GO

-- Allows the application to insert, update and delete records
ALTER ROLE db_datawriter
ADD MEMBER nvp_ledger_app;
GO