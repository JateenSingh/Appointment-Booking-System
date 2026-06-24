package com.acme.booking.exception;

/**
 * Thrown when an operation is not allowed for the appointment's current state
 * (e.g. cancelling an already cancelled appointment). Mapped to HTTP 409.
 */
public class InvalidAppointmentStateException extends RuntimeException {

    public InvalidAppointmentStateException(String message) {
        super(message);
    }
}
