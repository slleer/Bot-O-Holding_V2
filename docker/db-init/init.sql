/*
 * Idempotent MS SQL Server bootstrap script for Bot-O-Holding.
 * Executed by the db-init container via sqlcmd (reads environment variables as $(VAR_NAME)).
 *
 * Actions:
 *   1. Creates a dedicated sysadmin login ($(DB_ADMIN_USER)) to replace sa.
 *   2. Creates the application database ($(DB_NAME)) if it does not exist.
 *   3. Creates least-privilege runtime login/user ($(DB_APP_USER)): db_datareader, db_datawriter, EXECUTE on dbo.
 *   4. Creates schema migration login/user ($(DB_MIGRATOR_USER)) for Liquibase: db_ddladmin, db_datareader, db_datawriter, EXECUTE on dbo.
 *   5. Once $(DB_ADMIN_USER) is confirmed sysadmin, rotates sa to a random unrecoverable password and disables sa.
 */

SET NOCOUNT ON;
GO

USE [master];
GO

-- 1. Create dedicated sysadmin login (replacement for sa)
IF SUSER_ID(N'$(DB_ADMIN_USER)') IS NULL
BEGIN
    PRINT N'Creating sysadmin login [$(DB_ADMIN_USER)]...';
    CREATE LOGIN [$(DB_ADMIN_USER)]
        WITH PASSWORD = N'$(DB_ADMIN_PASSWORD)',
             CHECK_POLICY = ON,
             CHECK_EXPIRATION = OFF;
END
ELSE
BEGIN
    PRINT N'Login [$(DB_ADMIN_USER)] already exists.';
END
GO

ALTER SERVER ROLE [sysadmin] ADD MEMBER [$(DB_ADMIN_USER)];
GO

-- 2. Create database if missing
IF DB_ID(N'$(DB_NAME)') IS NULL
BEGIN
    PRINT N'Creating database [$(DB_NAME)]...';
    CREATE DATABASE [$(DB_NAME)];
END
ELSE
BEGIN
    PRINT N'Database [$(DB_NAME)] already exists.';
END
GO

-- 3. Create runtime app login (least-privilege)
IF SUSER_ID(N'$(DB_APP_USER)') IS NULL
BEGIN
    PRINT N'Creating app login [$(DB_APP_USER)]...';
    CREATE LOGIN [$(DB_APP_USER)]
        WITH PASSWORD = N'$(DB_APP_PASSWORD)',
             DEFAULT_DATABASE = [$(DB_NAME)],
             CHECK_POLICY = ON,
             CHECK_EXPIRATION = OFF;
END
ELSE
BEGIN
    PRINT N'Login [$(DB_APP_USER)] already exists.';
END
GO

-- 4. Create Liquibase migrator login
IF SUSER_ID(N'$(DB_MIGRATOR_USER)') IS NULL
BEGIN
    PRINT N'Creating migrator login [$(DB_MIGRATOR_USER)]...';
    CREATE LOGIN [$(DB_MIGRATOR_USER)]
        WITH PASSWORD = N'$(DB_MIGRATOR_PASSWORD)',
             DEFAULT_DATABASE = [$(DB_NAME)],
             CHECK_POLICY = ON,
             CHECK_EXPIRATION = OFF;
END
ELSE
BEGIN
    PRINT N'Login [$(DB_MIGRATOR_USER)] already exists.';
END
GO

-- 5. Configure database-scoped users and roles inside $(DB_NAME)
USE [$(DB_NAME)];
GO

IF DATABASE_PRINCIPAL_ID(N'$(DB_APP_USER)') IS NULL
BEGIN
    PRINT N'Creating database user [$(DB_APP_USER)] in [$(DB_NAME)]...';
    CREATE USER [$(DB_APP_USER)] FOR LOGIN [$(DB_APP_USER)];
END
GO

ALTER ROLE [db_datareader] ADD MEMBER [$(DB_APP_USER)];
ALTER ROLE [db_datawriter] ADD MEMBER [$(DB_APP_USER)];
GRANT EXECUTE ON SCHEMA::[dbo] TO [$(DB_APP_USER)];
GO

IF DATABASE_PRINCIPAL_ID(N'$(DB_MIGRATOR_USER)') IS NULL
BEGIN
    PRINT N'Creating database user [$(DB_MIGRATOR_USER)] in [$(DB_NAME)]...';
    CREATE USER [$(DB_MIGRATOR_USER)] FOR LOGIN [$(DB_MIGRATOR_USER)];
END
GO

ALTER ROLE [db_ddladmin] ADD MEMBER [$(DB_MIGRATOR_USER)];
ALTER ROLE [db_datareader] ADD MEMBER [$(DB_MIGRATOR_USER)];
ALTER ROLE [db_datawriter] ADD MEMBER [$(DB_MIGRATOR_USER)];
GRANT ALTER, EXECUTE ON SCHEMA::[dbo] TO [$(DB_MIGRATOR_USER)];
GO

-- 6. Rotate sa password to a random unrecoverable value and disable sa
--    (Only runs after confirming $(DB_ADMIN_USER) is an active sysadmin)
USE [master];
GO

IF IS_SRVROLEMEMBER('sysadmin', N'$(DB_ADMIN_USER)') = 1
   AND EXISTS (SELECT 1 FROM sys.server_principals WHERE name = N'sa' AND is_disabled = 0)
BEGIN
    PRINT N'Rotating [sa] password and disabling [sa] login...';
    DECLARE @randomSaPassword NVARCHAR(128) = CONCAT(
        CONVERT(NVARCHAR(36), NEWID()),
        N'!aA1',
        CONVERT(NVARCHAR(36), NEWID())
    );
    DECLARE @alterSaSql NVARCHAR(MAX) =
        N'ALTER LOGIN [sa] WITH PASSWORD = ' + QUOTENAME(@randomSaPassword, '''') + N', CHECK_POLICY = ON;';
    EXEC sp_executesql @alterSaSql;
    ALTER LOGIN [sa] DISABLE;
    PRINT N'[sa] login has been rotated and disabled.';
END
ELSE
BEGIN
    PRINT N'[sa] login is already disabled or admin check skipped.';
END
GO

PRINT N'Database initialization completed successfully.';
GO
