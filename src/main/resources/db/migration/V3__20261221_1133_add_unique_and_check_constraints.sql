-- Unique and CHECK rules (owner's choice 2026-12-23: they live here, not on the @Entity classes).
-- Runs AFTER Hibernate has created the tables (FlywayAfterHibernateConfig).
--
-- Safe to run on a database that already has some of these rules (e.g. one built when the rules were still
-- on the entities): PostgreSQL has no "ADD CONSTRAINT IF NOT EXISTS", so each rule is first dropped if it
-- exists and then added again. No foreign key points at these rules, so dropping them is safe.

-- roles: the code is stored in UPPER case, so this is case-insensitive in practice
ALTER TABLE roles DROP CONSTRAINT IF EXISTS uk_roles_code;
ALTER TABLE roles ADD CONSTRAINT uk_roles_code UNIQUE (code);

-- role_permissions: a role has each permission once
ALTER TABLE role_permissions DROP CONSTRAINT IF EXISTS uk_role_permissions_role_permission;
ALTER TABLE role_permissions ADD CONSTRAINT uk_role_permissions_role_permission UNIQUE (role_id, permission_code);

-- branches
ALTER TABLE branches DROP CONSTRAINT IF EXISTS uk_branches_code;
ALTER TABLE branches ADD CONSTRAINT uk_branches_code UNIQUE (code);
ALTER TABLE branches DROP CONSTRAINT IF EXISTS uk_branches_name;
ALTER TABLE branches ADD CONSTRAINT uk_branches_name UNIQUE (name);
ALTER TABLE branches DROP CONSTRAINT IF EXISTS ck_branches_code_format;
ALTER TABLE branches ADD CONSTRAINT ck_branches_code_format CHECK (code ~ '^[A-Za-z0-9-]{1,20}$');

-- employees: a plain UNIQUE allows many NULLs, which is what "card number unique when given" needs.
-- gender and "end_date >= hire_date" are checked in Java, not here (owner's choice 2026-12-23).
ALTER TABLE employees DROP CONSTRAINT IF EXISTS uk_employees_employee_code;
ALTER TABLE employees ADD CONSTRAINT uk_employees_employee_code UNIQUE (employee_code);
ALTER TABLE employees DROP CONSTRAINT IF EXISTS uk_employees_card_identity_no;
ALTER TABLE employees ADD CONSTRAINT uk_employees_card_identity_no UNIQUE (card_identity_no);
-- Left over from when these rules were on the entity (now checked in Java); gone on a fresh database.
ALTER TABLE employees DROP CONSTRAINT IF EXISTS ck_employees_gender;
ALTER TABLE employees DROP CONSTRAINT IF EXISTS ck_employees_end_date;

-- employee_branches: an employee is linked to a branch once
ALTER TABLE employee_branches DROP CONSTRAINT IF EXISTS uk_employee_branches_employee_branch;
ALTER TABLE employee_branches ADD CONSTRAINT uk_employee_branches_employee_branch UNIQUE (employee_id, branch_id);

-- user_accounts: one login per employee; username stored lowercase
ALTER TABLE user_accounts DROP CONSTRAINT IF EXISTS uk_user_accounts_employee;
ALTER TABLE user_accounts ADD CONSTRAINT uk_user_accounts_employee UNIQUE (employee_id);
ALTER TABLE user_accounts DROP CONSTRAINT IF EXISTS uk_user_accounts_username;
ALTER TABLE user_accounts ADD CONSTRAINT uk_user_accounts_username UNIQUE (username);
-- Left over from an older version of the entity; gone on a fresh database.
ALTER TABLE user_accounts DROP CONSTRAINT IF EXISTS ck_user_accounts_failed_login_attempts;
