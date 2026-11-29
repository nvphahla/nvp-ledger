-- stops a user from having two categories with the same name
-- sql server's default collation is case-insensitive, so "Food" and "food" also count as duplicates
USE NVPLedgerDB;
GO

IF OBJECT_ID(N'dbo.Categories', N'U') IS NULL
    THROW 51000, 'Expected table dbo.Categories was not found.', 1;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.key_constraints
    WHERE name = N'UQ_Categories_UserID_CategoryName'
      AND parent_object_id = OBJECT_ID(N'dbo.Categories', N'U')
      AND type = N'UQ'
)
BEGIN
    ALTER TABLE dbo.Categories
    ADD CONSTRAINT UQ_Categories_UserID_CategoryName UNIQUE (UserID, CategoryName);
END;
GO
