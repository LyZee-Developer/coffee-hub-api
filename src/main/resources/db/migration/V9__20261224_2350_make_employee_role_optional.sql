-- An employee may have no role yet; it can be given later (owner's choice 2026-12-24).
-- Hibernate's ddl-auto=update never removes a NOT NULL, so an existing database needs this script.
ALTER TABLE employees ALTER COLUMN role_id DROP NOT NULL;
