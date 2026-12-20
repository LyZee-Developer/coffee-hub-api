-- V1: authentication schema (tenant, shops, employees, assignments, accounts).
-- Design: docs/features/01-authentication/db-design.md (APPROVED 2026-12-13).

CREATE TABLE businesses (
    id         BIGINT GENERATED ALWAYS AS IDENTITY,
    name       VARCHAR(150) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_businesses PRIMARY KEY (id),
    CONSTRAINT ck_businesses_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE shops (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    business_id BIGINT       NOT NULL,
    name        VARCHAR(150) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT true,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_shops PRIMARY KEY (id),
    CONSTRAINT fk_shops_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT,
    CONSTRAINT uk_shops_business_id_id UNIQUE (business_id, id),
    CONSTRAINT ck_shops_name_not_blank CHECK (btrim(name) <> '')
);

CREATE UNIQUE INDEX uk_shops_business_name_lower ON shops (business_id, lower(name));

CREATE TABLE employees (
    id          BIGINT GENERATED ALWAYS AS IDENTITY,
    business_id BIGINT       NOT NULL,
    full_name   VARCHAR(150) NOT NULL,
    email       VARCHAR(254) NOT NULL,
    phone       VARCHAR(32),
    role        VARCHAR(20)  NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT true,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_employees PRIMARY KEY (id),
    CONSTRAINT fk_employees_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT,
    CONSTRAINT uk_employees_business_id_id UNIQUE (business_id, id),
    CONSTRAINT ck_employees_role CHECK (role IN ('OWNER', 'MANAGER', 'CASHIER')),
    CONSTRAINT ck_employees_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT ck_employees_email_format CHECK (email = btrim(email) AND position('@' in email) > 1)
);

CREATE UNIQUE INDEX uk_employees_email_lower ON employees (lower(email));

CREATE TABLE employee_shops (
    employee_id BIGINT      NOT NULL,
    shop_id     BIGINT      NOT NULL,
    business_id BIGINT      NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_employee_shops PRIMARY KEY (employee_id, shop_id),
    CONSTRAINT fk_employee_shops_employee FOREIGN KEY (business_id, employee_id)
        REFERENCES employees (business_id, id) ON DELETE RESTRICT,
    CONSTRAINT fk_employee_shops_shop FOREIGN KEY (business_id, shop_id)
        REFERENCES shops (business_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_employee_shops_shop_id ON employee_shops (shop_id);

CREATE TABLE user_accounts (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY,
    employee_id           BIGINT       NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    enabled               BOOLEAN      NOT NULL DEFAULT true,
    failed_login_attempts INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    password_changed_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_user_accounts PRIMARY KEY (id),
    CONSTRAINT fk_user_accounts_employee FOREIGN KEY (employee_id) REFERENCES employees (id) ON DELETE RESTRICT,
    CONSTRAINT uk_user_accounts_employee_id UNIQUE (employee_id),
    CONSTRAINT ck_user_accounts_failed_attempts CHECK (failed_login_attempts >= 0),
    CONSTRAINT ck_user_accounts_password_hash_not_blank CHECK (password_hash <> '')
);
