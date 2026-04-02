-- ================================================================
-- ATTENDANCE FINAL - PostgreSQL Database Setup
-- Run ONCE before starting the backend for the first time
-- ================================================================

-- Step 1: Create the database (run as postgres superuser)
-- psql -U postgres -c "CREATE DATABASE attendance_db;"

-- Step 2: Connect and run this file
-- psql -U postgres -d attendance_db -f database-setup.sql

-- ================================================================
-- NOTE: Spring Boot (ddl-auto=update) auto-creates all tables
-- on first startup. You only need to CREATE DATABASE manually.
-- This file is provided for reference / manual setup.
-- ================================================================

CREATE TABLE IF NOT EXISTS employees (
    id            BIGSERIAL    PRIMARY KEY,
    emp_id        VARCHAR(20)  UNIQUE NOT NULL,
    name          VARCHAR(100) NOT NULL,
    department    VARCHAR(100),
    email         VARCHAR(150) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'EMPLOYEE',
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS office_ip_config (
    id         BIGSERIAL   PRIMARY KEY,
    label      VARCHAR(100) NOT NULL,
    ip_address VARCHAR(50)  UNIQUE NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS employee_devices (
    id                 BIGSERIAL    PRIMARY KEY,
    emp_id             VARCHAR(20)  UNIQUE NOT NULL REFERENCES employees(emp_id),
    device_fingerprint VARCHAR(255) NOT NULL,
    device_info        VARCHAR(255),
    registered_at      TIMESTAMP    DEFAULT NOW(),
    registered_ip      VARCHAR(50),
    reset_requested    BOOLEAN      NOT NULL DEFAULT FALSE,
    reset_reason       TEXT,
    is_active          BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS attendance (
    id           BIGSERIAL   PRIMARY KEY,
    emp_id       VARCHAR(20) NOT NULL REFERENCES employees(emp_id),
    date         DATE        NOT NULL,
    login_time   TIMESTAMP,
    logout_time  TIMESTAMP,
    total_hours  VARCHAR(20),
    login_type   VARCHAR(10) NOT NULL DEFAULT 'OFFICE',
    login_ip     VARCHAR(50),
    status       VARCHAR(20) NOT NULL DEFAULT 'PRESENT',
    created_at   TIMESTAMP   DEFAULT NOW(),
    UNIQUE(emp_id, date)
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_att_emp_date ON attendance(emp_id, date);
CREATE INDEX IF NOT EXISTS idx_att_date     ON attendance(date);
CREATE INDEX IF NOT EXISTS idx_dev_emp      ON employee_devices(emp_id);

-- ================================================================
-- SEED DATA (DataInitializer.java also does this on startup)
-- ================================================================

-- Office IPs — YOUR two real public IPs
INSERT INTO office_ip_config (label, ip_address, active) VALUES
  ('Main Office WiFi',   '183.82.108.74', TRUE),
  ('Branch Office WiFi', '183.82.98.77',  TRUE)
ON CONFLICT (ip_address) DO NOTHING;

-- Default employees (passwords are hashed by DataInitializer on startup)
-- ADMIN001 / admin123   →  full admin access
-- EMP001-EMP005 / pass123  →  employee access
