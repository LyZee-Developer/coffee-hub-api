
-- =========================================
-- V4: INITIALIZE DEFAULT ADMIN ACCOUNT
-- =========================================

-- 1. Create ADMIN role
INSERT INTO roles (
    code,
    name,
    name_en,
    description,
    is_active
)
VALUES (
       'ADMIN',
       'អ្នកគ្រប់គ្រងប្រព័ន្ធ',
       'Administrator',
       'System Administrator Role',
       TRUE
   )
ON CONFLICT (code) DO NOTHING;


-- 2. Create ADMIN employee
INSERT INTO employees (
    id,
    role_id,
    employee_code,
    full_name,
    full_name_en,
    gender,
    job_title,
    hire_date,
    is_active
)
SELECT
    nextval('employees_id_seq'),
    r.id,
    'EMP-ADMIN',
    'Administrator',
    'Administrator',
    'MALE',
    'System Administrator',
    CURRENT_DATE,
    TRUE
FROM roles r
WHERE r.code = 'ADMIN'
  AND NOT EXISTS (
    SELECT 1
    FROM employees e
    WHERE e.employee_code = 'EMP-ADMIN'
);

-- 3. Create ADMIN user account
INSERT INTO user_accounts (
    employee_id,
    username,
    password_hash,
    enabled,
    failed_login_attempts,
    locked_until,
    last_login_at,
    password_changed_at
)

SELECT
    e.id,
    'admin@9900',
    '$2a$12$FIyE4Bjrh.6/RUNn0xIo3ux9o.LZG/32lk4GXUPvuo6vR4JcaM1pK',
    TRUE,
    0,
    NULL,
    NULL,
    CURRENT_TIMESTAMP
FROM employees e
WHERE e.employee_code = 'EMP-ADMIN'
  AND NOT EXISTS (
    SELECT 1
    FROM user_accounts ua
    WHERE LOWER(ua.username) = 'admin@9900'
);
