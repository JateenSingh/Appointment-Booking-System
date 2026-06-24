package com.acme.booking.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Command to move an existing appointment to a new slot.
 *
 * <p>{@code expectedVersion} carries the optimistic-locking token the client
 * last observed. If it no longer matches the persisted row the update is
 * rejected with HTTP 409.</p>
 */
public record RescheduleAppointmentRequest(

        @NotNull(message = "date is required")
        @FutureOrPresent(message = "date must be today or in the future")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate date,

        @NotNull(message = "startTime is required")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm[:ss]")
                LocalTime startTime,

        @NotNull(message = "expectedVersion is required for optimistic locking")
        Long expectedVersion) {
}
