package com.acme.booking.domain;

/**
 * Lifecycle state of a {@link Branch}.
 */
public enum BranchStatus {
    /** Branch is open and accepting appointments. */
    ACTIVE,
    /** Branch is temporarily not accepting appointments. */
    INACTIVE
}
