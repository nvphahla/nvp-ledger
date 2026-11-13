SELECT name, create_date-- Checks if the database exists, and when was it created?
FROM sys.databases
WHERE name = N'NVPLedgerDB';

-- Checks if SQL login allowed? (1 = Windows only, 0 = mixed mode)
SELECT SERVERPROPERTY('IsIntegratedSecurityOnly') AS WindowsOnly;

-- Checks which TCP port is this connection using? (NULL = not using TCP)
SELECT local_tcp_port
FROM sys.dm_exec_connections
WHERE session_id = @@SPID;