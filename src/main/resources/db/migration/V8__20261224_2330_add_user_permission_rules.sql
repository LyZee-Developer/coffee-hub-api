-- A user has each permission only once.
ALTER TABLE user_permissions DROP CONSTRAINT IF EXISTS uk_user_permissions_user_account_permission;
ALTER TABLE user_permissions
    ADD CONSTRAINT uk_user_permissions_user_account_permission UNIQUE (user_account_id, permission_code);

-- Find the users that have a permission (user_account_id is covered by the unique rule above).
CREATE INDEX IF NOT EXISTS ix_user_permissions_permission_code ON user_permissions (permission_code);
