-- ============ auth_db ============
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(255) NOT NULL CHECK (role IN ('STUDENT', 'ADMIN')),
    enabled       BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE refresh_tokens (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,   -- SHA-256 of the token, never the token itself
    expires_at TIMESTAMPTZ NOT NULL,
    revoked    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_refresh_user ON refresh_tokens (user_id);

-- ============ course_db ============
CREATE TABLE courses (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    description VARCHAR(2000),
    category    VARCHAR(255) NOT NULL,
    duration    VARCHAR(255),
    trainer     VARCHAR(255),
    fee         NUMERIC(10, 2) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    created_at  TIMESTAMPTZ,
    updated_at  TIMESTAMPTZ
);

-- ============ enrollment_db ============
CREATE TABLE enrollments (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT NOT NULL,
    course_id       BIGINT NOT NULL,
    course_title    VARCHAR(255) NOT NULL,        -- snapshot, so listings need no call to course-service
    amount          NUMERIC(10, 2) NOT NULL,
    enrollment_date TIMESTAMP NOT NULL,
    status          VARCHAR(255) NOT NULL
        CHECK (status IN ('PENDING_PAYMENT', 'CONFIRMED', 'FAILED', 'CANCELLED')),
    CONSTRAINT uk_student_course UNIQUE (student_id, course_id)
);

CREATE TABLE payments (
    id                BIGSERIAL PRIMARY KEY,
    enrollment_id     BIGINT NOT NULL,
    amount            NUMERIC(10, 2) NOT NULL,
    provider          VARCHAR(255) NOT NULL,
    provider_order_id VARCHAR(255) NOT NULL,
    status            VARCHAR(255) NOT NULL
        CHECK (status IN ('CREATED', 'SUCCESS', 'FAILED', 'REFUNDED', 'CANCELLED')),
    created_at        TIMESTAMP NOT NULL
);