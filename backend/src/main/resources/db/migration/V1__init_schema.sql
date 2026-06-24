-- Appointment Booking System :: initial schema

CREATE TABLE branch (
    id                    UUID PRIMARY KEY,
    name                  VARCHAR(120)  NOT NULL,
    address_line          VARCHAR(255)  NOT NULL,
    city                  VARCHAR(120)  NOT NULL,
    postal_code           VARCHAR(20)   NOT NULL,
    phone                 VARCHAR(30)   NOT NULL,
    opening_time          TIME          NOT NULL,
    closing_time          TIME          NOT NULL,
    slot_duration_minutes INTEGER       NOT NULL CHECK (slot_duration_minutes > 0),
    status                VARCHAR(20)   NOT NULL,
    version               BIGINT        NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ   NOT NULL,
    updated_at            TIMESTAMPTZ   NOT NULL,
    CONSTRAINT chk_branch_hours CHECK (closing_time > opening_time)
);

CREATE TABLE appointment (
    id               UUID PRIMARY KEY,
    reference        VARCHAR(20)   NOT NULL,
    branch_id        UUID          NOT NULL REFERENCES branch (id),
    customer_name    VARCHAR(120)  NOT NULL,
    customer_email   VARCHAR(254)  NOT NULL,
    customer_phone   VARCHAR(30)   NOT NULL,
    appointment_date DATE          NOT NULL,
    start_time       TIME          NOT NULL,
    end_time         TIME          NOT NULL,
    notes            VARCHAR(1000),
    status           VARCHAR(20)   NOT NULL,
    version          BIGINT        NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_appointment_reference UNIQUE (reference)
);

CREATE INDEX idx_appointment_branch_date
    ON appointment (branch_id, appointment_date);

-- Prevent double-booking: a branch/date/start-time may have at most one
-- non-cancelled appointment. Cancelled rows are excluded so the slot frees up.
CREATE UNIQUE INDEX uq_appointment_active_slot
    ON appointment (branch_id, appointment_date, start_time)
    WHERE status <> 'CANCELLED';
