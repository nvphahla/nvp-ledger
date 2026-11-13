SELECT -- Checks if the server login exists
    name AS LoginName,
    type_desc AS LoginType,
    is_disabled AS IsDisabled
FROM sys.server_principals
WHERE name = 'nvp_ledger_app';


SELECT -- Checks if the database user exists
    name AS DatabaseUser,
    type_desc AS UserType
FROM sys.database_principals
WHERE name = 'nvp_ledger_app';


SELECT -- Checks the assigned database roles
    member.name AS DatabaseUser,
    role.name AS DatabaseRole
FROM sys.database_role_members AS drm
INNER JOIN sys.database_principals AS role
    ON drm.role_principal_id = role.principal_id
INNER JOIN sys.database_principals AS member
    ON drm.member_principal_id = member.principal_id
WHERE member.name = 'nvp_ledger_app';