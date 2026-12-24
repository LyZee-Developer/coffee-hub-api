-- Permissions are a flat list: they no longer have a parent (owner's choice 2026-12-24).
-- Dropping the column also drops its foreign key (fk_permissions_parent) and its index (ix_permissions_parent_code).
ALTER TABLE permissions DROP COLUMN IF EXISTS parent_code;
