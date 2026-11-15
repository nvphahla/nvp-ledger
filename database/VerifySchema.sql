-- DATABASE VERIFICATION
-- Query 1: Verify unique indexes and composite key on Categories
SELECT
    i.name AS IndexName,
    i.is_primary_key AS IsPrimaryKey,
    i.is_unique_constraint AS IsUniqueConstraint,
    c.name AS ColumnName,
    ic.key_ordinal AS ColumnOrder
FROM sys.indexes i
JOIN sys.index_columns ic
    ON i.object_id = ic.object_id
    AND i.index_id = ic.index_id
JOIN sys.columns c
    ON ic.object_id = c.object_id
    AND ic.column_id = c.column_id
WHERE i.object_id = OBJECT_ID('dbo.Categories')
  AND i.is_unique = 1
  AND ic.is_included_column = 0
ORDER BY i.name, ic.key_ordinal;

-- ============================================================
-- Query 2: Verify foreign key relationships
-- Checks relationships between Users, Categories, Transactions and Budgets.

SELECT
    fk.name AS ForeignKeyName,
    OBJECT_NAME(fkc.parent_object_id) AS ChildTable,
    pc.name AS ChildColumn,
    OBJECT_NAME(fkc.referenced_object_id) AS ReferencedTable,
    rc.name AS ReferencedColumn,
    fkc.constraint_column_id AS ColumnOrder
FROM sys.foreign_keys fk
JOIN sys.foreign_key_columns fkc
    ON fk.object_id = fkc.constraint_object_id
JOIN sys.columns pc
    ON fkc.parent_object_id = pc.object_id
    AND fkc.parent_column_id = pc.column_id
JOIN sys.columns rc
    ON fkc.referenced_object_id = rc.object_id
    AND fkc.referenced_column_id = rc.column_id
WHERE OBJECT_NAME(fkc.parent_object_id)
    IN ('Categories', 'Transactions', 'Budgets')
ORDER BY ChildTable, ForeignKeyName, ColumnOrder;

-- =================================================
-- Query 3: Verify application database role membership
-- Checks the database roles assigned to nvp_ledger_app.
-- Confirms the application's database access permissions.

-- Check database role membership for the application account.
SELECT
    member.name AS DatabaseUser,
    role.name AS DatabaseRole
FROM sys.database_role_members drm
JOIN sys.database_principals role
    ON drm.role_principal_id = role.principal_id
JOIN sys.database_principals member
    ON drm.member_principal_id = member.principal_id
WHERE member.name = 'nvp_ledger_app';

