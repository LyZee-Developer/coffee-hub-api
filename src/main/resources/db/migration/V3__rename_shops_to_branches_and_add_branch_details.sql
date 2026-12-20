-- V3: rename shops -> branches and add branch details (code, contact, settings, audit).
-- Design: docs/features/03-branch-management/db-design.md (APPROVED 2026-12-14).
-- V1 and V2 are not edited; their table names (shops, employee_shops) stay in those files.

-- Part A: rename (rows, identity values and foreign keys are kept) -----------------------------

ALTER TABLE shops RENAME TO branches;
ALTER TABLE employee_shops RENAME TO employee_branches;
ALTER TABLE employee_branches RENAME COLUMN shop_id TO branch_id;

ALTER TABLE branches RENAME CONSTRAINT pk_shops TO pk_branches;
ALTER TABLE branches RENAME CONSTRAINT fk_shops_business TO fk_branches_business;
ALTER TABLE branches RENAME CONSTRAINT uk_shops_business_id_id TO uk_branches_business_id_id;
ALTER TABLE branches RENAME CONSTRAINT ck_shops_name_not_blank TO ck_branches_name_not_blank;
ALTER INDEX uk_shops_business_name_lower RENAME TO uk_branches_business_name_lower;

ALTER TABLE employee_branches RENAME CONSTRAINT pk_employee_shops TO pk_employee_branches;
ALTER TABLE employee_branches RENAME CONSTRAINT fk_employee_shops_employee TO fk_employee_branches_employee;
ALTER TABLE employee_branches RENAME CONSTRAINT fk_employee_shops_shop TO fk_employee_branches_branch;
ALTER INDEX idx_employee_shops_shop_id RENAME TO idx_employee_branches_branch_id;

ALTER SEQUENCE shops_id_seq RENAME TO branches_id_seq;

-- Part B: new columns ---------------------------------------------------------------------------

-- code is nullable until it is backfilled below
ALTER TABLE branches ADD COLUMN code           VARCHAR(20);
ALTER TABLE branches ADD COLUMN phone          VARCHAR(32);
ALTER TABLE branches ADD COLUMN address        VARCHAR(255);
ALTER TABLE branches ADD COLUMN city           VARCHAR(100);
ALTER TABLE branches ADD COLUMN receipt_footer VARCHAR(255);
ALTER TABLE branches ADD COLUMN latitude       NUMERIC(9, 6);
ALTER TABLE branches ADD COLUMN longitude      NUMERIC(9, 6);
ALTER TABLE branches ADD COLUMN created_by     BIGINT;
ALTER TABLE branches ADD COLUMN updated_by     BIGINT;

ALTER TABLE branches ADD COLUMN timezone VARCHAR(50)   NOT NULL DEFAULT 'Asia/Phnom_Penh';
ALTER TABLE branches ADD COLUMN currency VARCHAR(3)    NOT NULL DEFAULT 'USD';
ALTER TABLE branches ADD COLUMN tax_rate NUMERIC(5, 2) NOT NULL DEFAULT 0;

-- Backfill code: BR001, BR002, ... per business, ordered by id.
-- The CASE avoids lpad() truncating numbers above 999 (lpad('1000', 3, '0') = '100').
UPDATE branches b
SET    code = 'BR' || CASE WHEN n.rn < 1000 THEN lpad(n.rn::text, 3, '0') ELSE n.rn::text END
FROM  (SELECT id, row_number() OVER (PARTITION BY business_id ORDER BY id) AS rn FROM branches) n
WHERE  b.id = n.id;

ALTER TABLE branches ALTER COLUMN code SET NOT NULL;

-- Constraints and indexes -----------------------------------------------------------------------

ALTER TABLE branches ADD CONSTRAINT ck_branches_code_format CHECK (code ~ '^[A-Za-z0-9-]+$');
ALTER TABLE branches ADD CONSTRAINT ck_branches_currency CHECK (currency IN ('USD', 'KHR'));
ALTER TABLE branches ADD CONSTRAINT ck_branches_tax_rate_range CHECK (tax_rate BETWEEN 0 AND 100);
ALTER TABLE branches ADD CONSTRAINT ck_branches_latitude_range
    CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90);
ALTER TABLE branches ADD CONSTRAINT ck_branches_longitude_range
    CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);
ALTER TABLE branches ADD CONSTRAINT ck_branches_coordinates_pair
    CHECK ((latitude IS NULL) = (longitude IS NULL));

CREATE UNIQUE INDEX uk_branches_business_code_lower ON branches (business_id, lower(code));

-- Composite FKs: the creator/editor must be an employee of the same business.
-- NULL created_by/updated_by is not checked (MATCH SIMPLE), as intended.
ALTER TABLE branches ADD CONSTRAINT fk_branches_created_by
    FOREIGN KEY (business_id, created_by) REFERENCES employees (business_id, id) ON DELETE RESTRICT;
ALTER TABLE branches ADD CONSTRAINT fk_branches_updated_by
    FOREIGN KEY (business_id, updated_by) REFERENCES employees (business_id, id) ON DELETE RESTRICT;

CREATE INDEX idx_branches_business_created_by ON branches (business_id, created_by);
CREATE INDEX idx_branches_business_updated_by ON branches (business_id, updated_by);

COMMENT ON COLUMN branches.created_by IS 'NULL = created before Feature 3 or by the dev seeder';
COMMENT ON COLUMN branches.tax_rate   IS 'percent, 0..100';
