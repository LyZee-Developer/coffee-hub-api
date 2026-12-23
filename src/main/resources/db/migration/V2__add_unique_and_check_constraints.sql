
ALTER TABLE roles ADD CONSTRAINT uk_roles_code UNIQUE (code);

ALTER TABLE role_permissions ADD CONSTRAINT uk_role_permissions_role_permission UNIQUE (role_id, permission_code);

ALTER TABLE branches ADD CONSTRAINT uk_branches_code UNIQUE (code);
ALTER TABLE branches ADD CONSTRAINT uk_branches_name UNIQUE (name);
ALTER TABLE branches ADD CONSTRAINT ck_branches_code_format CHECK (code ~ '^[A-Za-z0-9-]{1,20}$');

-- employees: a plain UNIQUE allows many NULLs, which is what "card number unique when given" needs.
-- gender and "end_date >= hire_date" are checked in Java, not here (owner's choice 2026-12-23).
ALTER TABLE employees ADD CONSTRAINT uk_employees_employee_code UNIQUE (employee_code);
ALTER TABLE employees ADD CONSTRAINT uk_employees_card_identity_no UNIQUE (card_identity_no);

-- employee_branches: an employee is linked to a branch once
ALTER TABLE employee_branches ADD CONSTRAINT uk_employee_branches_employee_branch UNIQUE (employee_id, branch_id);

-- user_accounts: one login per employee; username stored lowercase
ALTER TABLE user_accounts ADD CONSTRAINT uk_user_accounts_employee UNIQUE (employee_id);
ALTER TABLE user_accounts ADD CONSTRAINT uk_user_accounts_username UNIQUE (username);
