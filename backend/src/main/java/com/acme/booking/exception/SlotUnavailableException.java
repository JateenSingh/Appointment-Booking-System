package com.acme.booking.exception;

/**
 * Thrown when the requested slot is outside operating hours, not aligned to the
 * branch slot grid, or already taken by another customer. Mapped to HTTP 409.
 */
public class SlotUnavailableException extends RuntimeException {

    public SlotUnavailableException(String message) {
        super(message);
    }
}
