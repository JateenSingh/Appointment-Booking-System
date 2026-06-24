package com.acme.booking.web.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Command to book a new appointment.
 */
public record CreateAppointmentRequest(

        @NotNull(message = "branchId is required")
        UUID branchId,

        @NotBlank(message = "customerName is required")
        @Size(max = 120)
        String customerName,

        @NotBlank(message = "customerEmail is required")
        @Email(message = "customerEmail must be a valid email address")
        @Size(max = 254)
        String customerEmail,

        @NotBlank(message = "customerPhone is required")
        @Pattern(regexp = "^[+0-9 ()-]{7,20}$", message = "customerPhone must be a valid phone number")
        String customerPhone,

        @NotNull(message = "date is required")
        @FutureOrPresent(message = "date must be today or in the future")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate date,

        @NotNull(message = "startTime is required")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm[:ss]")
                LocalTime startTime,

        @Size(max = 1000)
        String notes) {
}
