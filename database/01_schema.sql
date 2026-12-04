-- Online Library Management System - PostgreSQL Schema (Supabase)
-- Safe, idempotent initialization script.

CREATE TABLE IF NOT EXISTS users (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(120) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'MEMBER')),
    membership_code VARCHAR(30)  UNIQUE,
    phone           VARCHAR(20),
    department      VARCHAR(100),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS books (
    id               BIGSERIAL PRIMARY KEY,
    isbn             VARCHAR(20)  NOT NULL UNIQUE,
    title            VARCHAR(200) NOT NULL,
    author           VARCHAR(150) NOT NULL,
    category         VARCHAR(100) NOT NULL,
    publisher        VARCHAR(150),
    publish_year     INTEGER      CHECK (publish_year IS NULL OR (publish_year >= 1450 AND publish_year <= 2100)),
    shelf_location   VARCHAR(50),
    total_copies     INTEGER      NOT NULL CHECK (total_copies >= 0),
    available_copies INTEGER      NOT NULL CHECK (available_copies >= 0 AND available_copies <= total_copies),
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS borrow_transactions (
    id          BIGSERIAL PRIMARY KEY,
    book_id     BIGINT         NOT NULL REFERENCES books(id) ON DELETE RESTRICT,
    member_id   BIGINT         NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    issued_by   BIGINT         NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    issue_date  DATE           NOT NULL DEFAULT CURRENT_DATE,
    due_date    DATE           NOT NULL CHECK (due_date >= issue_date),
    return_date DATE,
    status      VARCHAR(20)    NOT NULL CHECK (status IN ('ISSUED', 'RETURNED', 'OVERDUE')),
    fine_amount NUMERIC(10, 2) NOT NULL DEFAULT 0.00 CHECK (fine_amount >= 0),
    remarks     TEXT,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS notifications (
    id                     BIGSERIAL PRIMARY KEY,
    user_id                BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title                  VARCHAR(150) NOT NULL,
    message                TEXT         NOT NULL,
    type                   VARCHAR(30)  NOT NULL CHECK (type IN ('BOOK_ISSUED', 'BOOK_RETURNED', 'DUE_SOON', 'OVERDUE', 'ACCOUNT', 'GENERAL')),
    is_read                BOOLEAN      NOT NULL DEFAULT FALSE,
    related_transaction_id BIGINT       REFERENCES borrow_transactions(id) ON DELETE SET NULL,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Indexes for search, filtering, and reporting
CREATE INDEX IF NOT EXISTS idx_users_role_status       ON users(role, status);
CREATE INDEX IF NOT EXISTS idx_books_title             ON books(title);
CREATE INDEX IF NOT EXISTS idx_books_author            ON books(author);
CREATE INDEX IF NOT EXISTS idx_books_category          ON books(category);
CREATE INDEX IF NOT EXISTS idx_tx_member_status        ON borrow_transactions(member_id, status);
CREATE INDEX IF NOT EXISTS idx_tx_book_status          ON borrow_transactions(book_id, status);
CREATE INDEX IF NOT EXISTS idx_notifications_user_read ON notifications(user_id, is_read, created_at DESC);
