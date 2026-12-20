-- V2: Feature 2 - force a password change after create / reset.
-- Design: docs/features/02-employee-management/db-design.md
ALTER TABLE user_accounts
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT false;

COMMENT ON COLUMN user_accounts.must_change_password IS
    'true after account creation or admin reset (temporary password); false once the employee sets their own password';
