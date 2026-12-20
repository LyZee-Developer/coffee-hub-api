-- Runs AFTER Hibernate has created the tables from the @Entity classes (FlywayAfterHibernateConfig).
-- Indexes for the foreign keys that are not already the first column of a unique constraint.

-- Find the staff who have a role.
CREATE INDEX ix_employees_role_id ON employees (role_id);

-- Find the staff of a branch (employee_id is covered by uk_employee_branches_employee_branch).
CREATE INDEX ix_employee_branches_branch_id ON employee_branches (branch_id);

-- Find the roles that have a permission (role_id is covered by uk_role_permissions_role_permission).
CREATE INDEX ix_role_permissions_permission_code ON role_permissions (permission_code);
