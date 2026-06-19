-- =============================================
-- API Monitor Dashboard — Database Schema
-- R2DBC does not support auto DDL like JPA,
-- so we define tables manually here.
-- =============================================

-- Users table
CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    is_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    otp         VARCHAR(10),
    otp_expiry  TIMESTAMP,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Ensure columns exist if table was already created
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS otp VARCHAR(10);
ALTER TABLE users ADD COLUMN IF NOT EXISTS otp_expiry TIMESTAMP;

-- Force existing test users to be verified so we don't lock ourselves out
UPDATE users SET is_verified = TRUE WHERE is_verified = FALSE AND otp IS NULL;

-- Monitored APIs table
CREATE TABLE IF NOT EXISTS monitored_apis (
    id                BIGSERIAL    PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name              VARCHAR(100) NOT NULL,
    url               VARCHAR(500) NOT NULL,
    method            VARCHAR(10)  NOT NULL DEFAULT 'GET',
    expected_status   INT          NOT NULL DEFAULT 200,
    timeout_seconds   INT          NOT NULL DEFAULT 5,
    interval_minutes  INT          NOT NULL DEFAULT 5,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    current_status    VARCHAR(10)  NOT NULL DEFAULT 'UNKNOWN',
    created_at        TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- API Check History table
CREATE TABLE IF NOT EXISTS api_check_history (
    id             BIGSERIAL    PRIMARY KEY,
    api_id         BIGINT       NOT NULL REFERENCES monitored_apis(id) ON DELETE CASCADE,
    status_code    INT,
    response_time  BIGINT,
    success        BOOLEAN      NOT NULL,
    error_message  VARCHAR(500),
    checked_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Notifications table
CREATE TABLE IF NOT EXISTS notifications (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message     VARCHAR(500) NOT NULL,
    read        BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Indexes for common queries
CREATE INDEX IF NOT EXISTS idx_monitored_apis_user_id ON monitored_apis(user_id);
CREATE INDEX IF NOT EXISTS idx_api_check_history_api_id ON api_check_history(api_id);
CREATE INDEX IF NOT EXISTS idx_api_check_history_checked_at ON api_check_history(checked_at);
CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_read ON notifications(user_id, read);
