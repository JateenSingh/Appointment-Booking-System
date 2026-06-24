package com.acme.booking.web.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Command to cancel an appointment, guarded by the optimistic-locking token.
 */
public record CancelAppointmentRequest(

        @NotNull(message = "expectedVersion is required for optimistic locking")
        Long expectedVersion) {
}
