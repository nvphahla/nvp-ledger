USE NVPledgerDB;
GO

SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    -- 1. Confirm the real administrator exists.
    IF NOT EXISTS (
        SELECT 1
        FROM dbo.Users
        WHERE UserId = 3
          AND FullName = 'Neo Phahla'
          AND Role = 'ADMIN'
    )
        THROW 51200, 'ADMIN protection check failed.', 1;

    -- 2. Confirm all three testing accounts.
    IF (
        SELECT COUNT(*)
        FROM dbo.Users
        WHERE UserId IN (1, 2, 4)
          AND Role = 'USER'
    ) <> 3
        THROW 51201, 'Testing account validation failed.', 1;

    IF EXISTS (
        SELECT 1
        FROM dbo.Users
        WHERE
            (UserId = 1 AND Email <> 'matlala@example.com')
         OR (UserId = 2 AND Email <> 'second@example.com')
         OR (UserId = 4 AND Email <> 'tlale@gmail.com')
    )
        THROW 51202, 'Account identity mismatch.', 1;

    -- 3. Verify expected financial record counts.
    IF (SELECT COUNT(*) FROM dbo.Notifications
        WHERE UserID IN (1, 2, 4)) <> 9
        THROW 51203, 'Unexpected notification count.', 1;

    IF (SELECT COUNT(*) FROM dbo.Transactions
        WHERE UserID IN (1, 2, 4)) <> 5
        THROW 51204, 'Unexpected transaction count.', 1;

    IF (SELECT COUNT(*) FROM dbo.Budgets
        WHERE UserID IN (1, 2, 4)) <> 1
        THROW 51205, 'Unexpected budget count.', 1;

    IF (SELECT COUNT(*) FROM dbo.Categories
        WHERE UserID IN (1, 2, 4)) <> 3
        THROW 51206, 'Unexpected category count.', 1;

    -- 4. Delete dependent records first.
    DELETE FROM dbo.Notifications
    WHERE UserID IN (1, 2, 4);

    IF @@ROWCOUNT <> 9
        THROW 51207, 'Notification deletion mismatch.', 1;

    DELETE FROM dbo.Transactions
    WHERE UserID IN (1, 2, 4);

    IF @@ROWCOUNT <> 5
        THROW 51208, 'Transaction deletion mismatch.', 1;

    DELETE FROM dbo.Budgets
    WHERE UserID IN (1, 2, 4);

    IF @@ROWCOUNT <> 1
        THROW 51209, 'Budget deletion mismatch.', 1;

    DELETE FROM dbo.Categories
    WHERE UserID IN (1, 2, 4);

    IF @@ROWCOUNT <> 3
        THROW 51210, 'Category deletion mismatch.', 1;

    -- 5. Delete the three testing accounts.
    DELETE FROM dbo.Users
    WHERE UserId IN (1, 2, 4)
      AND Role = 'USER';

    IF @@ROWCOUNT <> 3
        THROW 51211, 'Account deletion mismatch.', 1;

    -- 6. Verify ADMIN remains.
    IF NOT EXISTS (
        SELECT 1
        FROM dbo.Users
        WHERE UserId = 3
          AND FullName = 'Neo Phahla'
          AND Role = 'ADMIN'
    )
        THROW 51212, 'ADMIN account verification failed.', 1;

    COMMIT TRANSACTION;

    PRINT 'NVP LEDGER testing-data cleanup completed successfully.';
END TRY
BEGIN CATCH

    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;

    THROW;
END CATCH;
GO
