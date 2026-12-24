-- Runs AFTER Hibernate has created permission_items from the PermissionItem entity (FlywayAfterHibernateConfig).
-- Safe to run again: PostgreSQL has no "ADD CONSTRAINT IF NOT EXISTS", so each rule is dropped first if it exists.

-- The same item only once in a permission.
ALTER TABLE permission_items DROP CONSTRAINT IF EXISTS uk_permission_items_permission_item;
ALTER TABLE permission_items
    ADD CONSTRAINT uk_permission_items_permission_item UNIQUE (permission_code, item_code);

-- A permission cannot be an item of itself.
ALTER TABLE permission_items DROP CONSTRAINT IF EXISTS ck_permission_items_not_itself;
ALTER TABLE permission_items
    ADD CONSTRAINT ck_permission_items_not_itself CHECK (permission_code <> item_code);

-- Find the permissions that contain an item (permission_code is covered by the unique rule above).
CREATE INDEX IF NOT EXISTS ix_permission_items_item_code ON permission_items (item_code);
