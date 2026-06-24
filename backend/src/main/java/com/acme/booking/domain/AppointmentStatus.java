package com.acme.booking.domain;

/**
 * Lifecycle state of an {@link Appointment}.
 */
public enum AppointmentStatus {
    /** Created and awaiting (simulated) confirmation. */
    PENDING,
    /** Confirmed to the customer. */
    CONFIRMED,
    /** Cancelled by the customer or staff. */
    CANCELLED
}
