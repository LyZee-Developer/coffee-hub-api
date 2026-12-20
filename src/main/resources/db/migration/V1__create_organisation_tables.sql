-- V1: Organisation tables (fresh start).
-- Implements docs/features/04-organisation/db-design.md (Status: APPROVED 2026-12-20).
--
-- Order matters: employees must exist before any created_by / updated_by foreign key can point to it.
-- Tables created before employees (business_settings, roles, branches) get their
-- created_by / updated_by foreign keys with ALTER TABLE in section 3.
-- Nothing is ever deleted: all foreign keys use ON DELETE RESTRICT.

-- ---------------------------------------------------------------------------
-- 1. Tables that do not need employees yet
-- ---------------------------------------------------------------------------

CREATE TABLE business_settings (
    id                SMALLINT      NOT NULL,
    name              VARCHAR(150)  NOT NULL,
    name_en           VARCHAR(150),
    legal_name        VARCHAR(200),
    tax_number        VARCHAR(50),
    phone             VARCHAR(32),
    address           VARCHAR(255),
    logo_url          VARCHAR(500),
    base_currency     CHAR(3)       NOT NULL DEFAULT 'USD',
    tax_mode          VARCHAR(10)   NOT NULL DEFAULT 'EXCLUSIVE',
    default_tax_rate  NUMERIC(5,2)  NOT NULL DEFAULT 0,
    khr_rounding      INT           NOT NULL DEFAULT 100,
    default_language  VARCHAR(5)    NOT NULL DEFAULT 'km',
    receipt_header    VARCHAR(255),
    receipt_footer    VARCHAR(255),
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by        BIGINT,
    updated_at        TIMESTAMPTZ,
    updated_by        BIGINT,
    CONSTRAINT pk_business_settings PRIMARY KEY (id),
    CONSTRAINT ck_business_settings_single_row CHECK (id = 1),
    CONSTRAINT ck_business_settings_base_currency CHECK (base_currency IN ('USD', 'KHR')),
    CONSTRAINT ck_business_settings_tax_mode CHECK (tax_mode IN ('INCLUSIVE', 'EXCLUSIVE')),
    CONSTRAINT ck_business_settings_default_tax_rate CHECK (default_tax_rate BETWEEN 0 AND 100),
    CONSTRAINT ck_business_settings_khr_rounding CHECK (khr_rounding IN (1, 100, 500, 1000)),
    CONSTRAINT ck_business_settings_default_language CHECK (default_language IN ('km', 'en'))
);

CREATE TABLE roles (
    id           BIGINT        GENERATED ALWAYS AS IDENTITY,
    code         VARCHAR(50)   NOT NULL,
    name         VARCHAR(80)   NOT NULL,
    name_en      VARCHAR(80),
    description  VARCHAR(255),
    is_active    BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_at   TIMESTAMPTZ,
    updated_by   BIGINT,
    CONSTRAINT pk_roles PRIMARY KEY (id)
);
CREATE UNIQUE INDEX uk_roles_code_lower ON roles (lower(code));

CREATE TABLE permissions (
    code              VARCHAR(50)   NOT NULL,
    permission_group  VARCHAR(30)   NOT NULL,
    description       VARCHAR(255)  NOT NULL,
    CONSTRAINT pk_permissions PRIMARY KEY (code)
);

CREATE TABLE role_permissions (
    role_id          BIGINT       NOT NULL,
    permission_code  VARCHAR(50)  NOT NULL,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_code),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_code) REFERENCES permissions (code) ON DELETE RESTRICT
);
CREATE INDEX ix_role_permissions_permission_code ON role_permissions (permission_code);

CREATE TABLE branches (
    id          BIGINT        GENERATED ALWAYS AS IDENTITY,
    code        VARCHAR(20)   NOT NULL,
    name        VARCHAR(150)  NOT NULL,
    name_en     VARCHAR(150),
    phone       VARCHAR(32),
    address     VARCHAR(255),
    city        VARCHAR(100),
    timezone    VARCHAR(50)   NOT NULL DEFAULT 'Asia/Phnom_Penh',
    is_active   BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by  BIGINT,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    CONSTRAINT pk_branches PRIMARY KEY (id),
    CONSTRAINT ck_branches_code_format CHECK (code ~ '^[A-Za-z0-9-]{1,20}$')
);
CREATE UNIQUE INDEX uk_branches_code_lower ON branches (lower(code));
CREATE UNIQUE INDEX uk_branches_name_lower ON branches (lower(name));

-- ---------------------------------------------------------------------------
-- 2. Staff and login
-- ---------------------------------------------------------------------------

CREATE TABLE employees (
    id                BIGINT        GENERATED ALWAYS AS IDENTITY,
    role_id           BIGINT        NOT NULL,
    employee_code     VARCHAR(20)   NOT NULL,
    full_name         VARCHAR(150)  NOT NULL,
    full_name_en      VARCHAR(150),
    gender            VARCHAR(10)   NOT NULL,
    date_of_birth     DATE,
    card_identity_no  VARCHAR(30),
    phone_1           VARCHAR(32),
    phone_2           VARCHAR(32),
    address           VARCHAR(255),
    job_title         VARCHAR(80),
    hire_date         DATE,
    end_date          DATE,
    is_active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by        BIGINT,
    updated_at        TIMESTAMPTZ,
    updated_by        BIGINT,
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT fk_employees_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_employees_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_employees_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT,
    -- A plain UNIQUE allows many NULLs, which is what "unique when not null" needs.
    CONSTRAINT uk_employees_card_identity_no UNIQUE (card_identity_no),
    CONSTRAINT ck_employees_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),
    CONSTRAINT ck_employees_end_date CHECK (end_date IS NULL OR hire_date IS NULL OR end_date >= hire_date)
);
CREATE UNIQUE INDEX uk_employees_employee_code_lower ON employees (lower(employee_code));
CREATE INDEX ix_employees_role_id ON employees (role_id);
CREATE INDEX ix_employees_created_by ON employees (created_by);
CREATE INDEX ix_employees_updated_by ON employees (updated_by);

CREATE TABLE employee_branches (
    employee_id  BIGINT  NOT NULL,
    branch_id    BIGINT  NOT NULL,
    CONSTRAINT pk_employee_branches PRIMARY KEY (employee_id, branch_id),
    CONSTRAINT fk_employee_branches_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_employee_branches_branch FOREIGN KEY (branch_id) REFERENCES branches (id) ON DELETE RESTRICT
);
CREATE INDEX ix_employee_branches_branch_id ON employee_branches (branch_id);

CREATE TABLE user_accounts (
    id                     BIGINT        GENERATED ALWAYS AS IDENTITY,
    employee_id            BIGINT        NOT NULL,
    username               VARCHAR(50)   NOT NULL,
    password_hash          VARCHAR(100)  NOT NULL,
    enabled                BOOLEAN       NOT NULL DEFAULT TRUE,
    failed_login_attempts  INT           NOT NULL DEFAULT 0,
    locked_until           TIMESTAMPTZ,
    last_login_at          TIMESTAMPTZ,
    password_changed_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_at             TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by             BIGINT,
    updated_at             TIMESTAMPTZ,
    updated_by             BIGINT,
    CONSTRAINT pk_user_accounts PRIMARY KEY (id),
    CONSTRAINT fk_user_accounts_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_accounts_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_accounts_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT uk_user_accounts_employee UNIQUE (employee_id),
    CONSTRAINT ck_user_accounts_username_format CHECK (username ~ '^[A-Za-z0-9._-]{3,50}$'),
    CONSTRAINT ck_user_accounts_failed_login_attempts CHECK (failed_login_attempts >= 0)
);
CREATE UNIQUE INDEX uk_user_accounts_username_lower ON user_accounts (lower(username));
CREATE INDEX ix_user_accounts_created_by ON user_accounts (created_by);
CREATE INDEX ix_user_accounts_updated_by ON user_accounts (updated_by);

CREATE TABLE invitations (
    id           BIGINT        GENERATED ALWAYS AS IDENTITY,
    email        VARCHAR(254)  NOT NULL,
    role_id      BIGINT        NOT NULL,
    token_hash   VARCHAR(100)  NOT NULL,
    expires_at   TIMESTAMPTZ   NOT NULL,
    accepted_at  TIMESTAMPTZ,
    is_active    BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by   BIGINT,
    updated_at   TIMESTAMPTZ,
    updated_by   BIGINT,
    CONSTRAINT pk_invitations PRIMARY KEY (id),
    CONSTRAINT fk_invitations_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_invitations_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_invitations_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT uk_invitations_token_hash UNIQUE (token_hash)
);
CREATE INDEX ix_invitations_role_id ON invitations (role_id);
CREATE INDEX ix_invitations_created_by ON invitations (created_by);
CREATE INDEX ix_invitations_updated_by ON invitations (updated_by);

-- ---------------------------------------------------------------------------
-- 3. created_by / updated_by foreign keys for the tables created before employees
-- ---------------------------------------------------------------------------

ALTER TABLE business_settings
    ADD CONSTRAINT fk_business_settings_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_business_settings_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT;
CREATE INDEX ix_business_settings_created_by ON business_settings (created_by);
CREATE INDEX ix_business_settings_updated_by ON business_settings (updated_by);

ALTER TABLE roles
    ADD CONSTRAINT fk_roles_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_roles_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT;
CREATE INDEX ix_roles_created_by ON roles (created_by);
CREATE INDEX ix_roles_updated_by ON roles (updated_by);

ALTER TABLE branches
    ADD CONSTRAINT fk_branches_created_by FOREIGN KEY (created_by) REFERENCES employees (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_branches_updated_by FOREIGN KEY (updated_by) REFERENCES employees (id) ON DELETE RESTRICT;
CREATE INDEX ix_branches_created_by ON branches (created_by);
CREATE INDEX ix_branches_updated_by ON branches (updated_by);

-- ---------------------------------------------------------------------------
-- 4. Seed data (created_by stays empty: made by the migration)
-- ---------------------------------------------------------------------------

INSERT INTO business_settings (id, name, name_en)
VALUES (1, 'ហាងកាហ្វេ', 'Coffee Hub');

INSERT INTO roles (code, name, name_en) VALUES
    ('OWNER',   'ម្ចាស់ហាង',    'Owner'),
    ('MANAGER', 'អ្នកគ្រប់គ្រង', 'Manager'),
    ('CASHIER', 'អ្នកគិតលុយ',   'Cashier');
