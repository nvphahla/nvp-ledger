-- stops a user from having two categories with the same name
-- sql server's default collation is case-insensitive, so "Food" and "food" also count as duplicates
USE NVPLedgerDB;
GO

ALTER TABLE Categories
ADD CONSTRAINT UQ_Categories_UserID_CategoryName UNIQUE (UserID, CategoryName);
GO