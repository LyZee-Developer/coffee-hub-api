-- Runs AFTER Hibernate has added permissions.parent_code from the Permission entity (FlywayAfterHibernateConfig).
-- Find the children of a permission.
CREATE INDEX IF NOT EXISTS ix_permissions_parent_code ON permissions (parent_code);
