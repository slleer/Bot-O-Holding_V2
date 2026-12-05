/****** Object:  StoredProcedure [dbo].[purge_all_data]    Script Date: 12/7/2025 3:53:05 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
-- =============================================
-- Author:		SLEER
-- Create date: 07/11/2025
-- Description:	Purges all data from the Bot_Of_Holding database
-- =============================================
CREATE OR ALTER PROCEDURE [dbo].[purge_all_data]
AS
BEGIN
	SET NOCOUNT ON;

	DELETE FROM dbo.container_items;
	DELETE FROM dbo.item_specifications;
	DELETE FROM dbo.item_attributes;
	DELETE FROM dbo.user_settings;
	DELETE FROM dbo.users;
	DELETE FROM dbo.containers;
	DELETE FROM dbo.container_types;
	DELETE FROM dbo.items;
	DELETE FROM dbo.themes;
	DELETE FROM dbo.system_owners;
	DELETE FROM dbo.guilds;
	DELETE FROM dbo.owners;

END
GO
